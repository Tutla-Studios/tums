package net.tutla.tums.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.tutla.tums.platform.CustomContent;
import net.tutla.tums.platform.object.Blueprint;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The resource pack with the names and looks of what scripts add with {@code create custom}. Written to
 * {@code tums/generated} every time the game starts, with the pictures and models the scripts name in it, and those from
 * {@code tums/textures}.
 */
public final class TumsPack implements RepositorySource {
    private static final String NAMESPACE = CustomContent.NAMESPACE;
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}; // every one starts with this

    /** A mistake in how a script says something looks. The message is for its author */
    private static final class LookException extends Exception {
        LookException(String message) {
            super(message);
        }
    }

    private final Path scripts;
    private final Path textures;
    private final Path root;
    private final Map<String, JsonObject> files = new LinkedHashMap<>();
    /** Where a picture goes in the pack, without .png, and which it is */
    private final Map<String, Path> pictures = new LinkedHashMap<>();
    private final Set<String> itemLooks = new HashSet<>();
    private final Map<String, Identifier> entityTextures = new HashMap<>();
    private final Map<String, Identifier> entityModels = new HashMap<>();
    private final JsonObject names = new JsonObject();

    TumsPack(Path tumsDir, Path scripts) {
        this.scripts = scripts;
        textures = tumsDir.resolve("textures");
        root = tumsDir.resolve("generated");
        try {
            Files.createDirectories(textures);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Whether an item has a look of its own, and not that of what it is made from */
    boolean hasItemLook(String name) {
        return itemLooks.contains(name);
    }

    /** The picture on an entity, or null for the one of what it is made from */
    Identifier entityTexture(String name) {
        return entityTextures.get(name);
    }

    /** The item model an entity is shown as, or null if it has the shape of what it is made from */
    Identifier entityModel(String name) {
        return entityModels.get(name);
    }

    /**
     * @param texture the path of its picture as the script has it, or null
     * @param model   the path of its model as the script has it, or null
     * @return what is wrong with those, or null. It looks like what it is made from then
     */
    String add(TumsCustomContent.Custom custom, String texture, String model) {
        names.addProperty(custom.kind().name().toLowerCase() + "." + NAMESPACE + "." + custom.name(), title(custom.name()));
        try {
            addLook(custom, texture, model);
            return null;
        } catch (LookException e) {
            if (custom.kind() == Blueprint.Kind.BLOCK) addBlock(custom.name(), look(custom)); // it has no look at all without
            return e.getMessage();
        }
    }

    private void addLook(TumsCustomContent.Custom custom, String textureText, String modelText) throws LookException {
        String name = custom.name();
        Path picture = textureText == null ? null : file(textureText, "picture");
        if (picture == null && modelText == null && custom.kind() != Blueprint.Kind.ENTITY) {
            Path own = textures.resolve(name + ".png");
            if (Files.isRegularFile(own)) picture = own;
        }
        if (picture != null) checkPicture(picture);
        Path modelFile = modelText == null ? null : file(modelText, "model");
        switch (custom.kind()) {
            case ITEM -> {
                if (picture == null && modelFile == null) return; // it uses the model of the other
                String base = custom.base().getPath();
                boolean tool = base.matches(".*_(sword|axe|pickaxe|shovel|hoe|spear)|stick|mace");
                files.put("models/item/" + name, modelFile != null ? model(modelFile, picture, "item/" + name)
                        : model("minecraft:item/" + (tool ? "handheld" : "generated"), "layer0", texture("item/" + name, picture)));
                files.put("items/" + name, item(NAMESPACE + ":item/" + name));
                itemLooks.add(name);
            }
            case BLOCK -> {
                JsonObject look = null;
                if (modelFile != null) {
                    files.put("models/block/" + name, model(modelFile, picture, "block/" + name));
                } else if (picture != null) {
                    files.put("models/block/" + name, model("minecraft:block/cube_all", "all", texture("block/" + name, picture)));
                } else {
                    look = look(custom);
                }
                addBlock(name, look);
            }
            case ENTITY -> {
                if (modelFile != null) { // the game has no model files for entities, so it is drawn like an item
                    files.put("models/item/entity/" + name, model(modelFile, picture, "item/entity/" + name));
                    files.put("items/entity/" + name, item(NAMESPACE + ":item/entity/" + name));
                    entityModels.put(name, Identifier.fromNamespaceAndPath(NAMESPACE, "entity/" + name));
                } else if (picture != null) {
                    if (custom.base().getPath().equals("ender_dragon")) {
                        throw new LookException("Something made from an ender dragon cannot have a texture, only a model");
                    }
                    texture("entity/" + name, picture);
                    entityTextures.put(name, Identifier.fromNamespaceAndPath(NAMESPACE, "textures/entity/" + name + ".png"));
                }
            }
        }
    }

    /** @param look how it looks, or null for its own model */
    private void addBlock(String name, JsonObject look) {
        if (look == null) {
            look = new JsonObject();
            look.addProperty("model", NAMESPACE + ":block/" + name);
        }
        JsonObject variants = new JsonObject();
        variants.add("", look);
        JsonObject states = new JsonObject();
        states.add("variants", variants);
        files.put("blockstates/" + name, states);
        files.put("items/" + name, item(look.get("model").getAsString()));
    }

    // ---------------------------------------------------------------- the files of a script

    /** A path in a script goes from the scripts folder, or is a full one */
    private Path file(String text, String what) throws LookException {
        Path file;
        try {
            file = scripts.resolve(text.strip().replace('\\', '/')).toAbsolutePath().normalize();
        } catch (InvalidPathException e) {
            throw new LookException(text + " is not the path of a " + what + ". Write it with / between the folders");
        }
        if (!Files.isRegularFile(file)) throw new LookException("There is no " + what + " at " + file);
        return file;
    }

    private static void checkPicture(Path file) throws LookException {
        try (InputStream in = Files.newInputStream(file)) {
            if (Arrays.equals(in.readNBytes(PNG.length), PNG)) return;
        } catch (IOException e) {
            throw new LookException("Could not read " + file + ": " + e);
        }
        throw new LookException(file + " is not a PNG picture");
    }

    /** Puts a picture in the pack, and returns its name there */
    private String texture(String path, Path picture) {
        pictures.put(path, picture);
        return NAMESPACE + ":" + path;
    }

    /**
     * Reads a model, with its pictures changed to where they are in the pack.
     *
     * @param picture the one to use for all of it, or null for those the model names itself
     * @param path    the name for its pictures in the pack
     */
    private JsonObject model(Path file, Path picture, String path) throws LookException {
        JsonObject model;
        try {
            model = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (IOException | JsonParseException | IllegalStateException e) {
            throw new LookException(file + " is not a model the game can read. It has to be a .json file, in Blockbench: Export Block/Item Model");
        }
        boolean hasTextures = model.get("textures") instanceof JsonObject;
        if (model.has("textures") && !hasTextures || !model.has("elements") && !model.has("parent")) {
            throw new LookException(file + " is not a block or item model. In Blockbench use Export Block/Item Model");
        }
        JsonObject slots = hasTextures ? model.getAsJsonObject("textures") : new JsonObject();
        Map<Path, String> used = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> slot : slots.entrySet()) {
            JsonObject settings = slot.getValue() instanceof JsonObject object ? object : null;
            JsonElement value = settings != null ? settings.get("sprite") : slot.getValue();
            if (value == null || !value.isJsonPrimitive()) throw new LookException(file + " has something else than a picture for " + slot.getKey());
            String wanted = value.getAsString();
            if (wanted.startsWith("#")) continue; // the same as another one
            Path found = picture != null ? picture : besides(file, wanted);
            if (found == null) {
                if (gameHas(wanted, "textures", ".png")) continue;
                throw new LookException("The model " + file.getFileName() + " needs the picture " + wanted
                        + ".png, which is not next to it. Put it there, or say which one to use with texture");
            }
            checkPicture(found);
            if (!used.containsKey(found)) used.put(found, texture(used.isEmpty() ? path : path + "_" + used.size(), found));
            if (settings != null) settings.addProperty("sprite", used.get(found));
            else slot.setValue(new JsonPrimitive(used.get(found)));
        }
        if (picture != null && used.isEmpty()) {
            throw new LookException("The model " + file.getFileName() + " has no textures, so there is nothing to use the picture for");
        }
        if (!slots.isEmpty() && !slots.has("particle")) slots.add("particle", slots.entrySet().iterator().next().getValue()); // when it breaks
        if (model.has("parent")) {
            String parent = model.get("parent").getAsString();
            if (!parent.contains("builtin/") && !gameHas(parent, "models", ".json")) {
                throw new LookException("The model " + file.getFileName() + " is made from the model " + parent + ", which the game does not have");
            }
        }
        return model;
    }

    // Programs write a picture as item/ruby or somemod:item/ruby, and leave the file next to the model or, as in a
    // resource pack, in a textures folder next to the models one
    private static Path besides(Path model, String wanted) {
        String path = wanted.substring(wanted.indexOf(':') + 1) + ".png";
        try {
            List<Path> places = new ArrayList<>(List.of(model.resolveSibling(path), model.resolveSibling(path.substring(path.lastIndexOf('/') + 1))));
            for (Path folder = model.getParent(); folder != null && folder.getFileName() != null; folder = folder.getParent()) {
                if (folder.getFileName().toString().equals("models")) places.add(folder.resolveSibling("textures").resolve(path));
            }
            return places.stream().filter(Files::isRegularFile).findFirst().orElse(null);
        } catch (InvalidPathException e) {
            return null;
        }
    }

    private static boolean gameHas(String name, String folder, String ending) {
        Identifier id = Identifier.tryParse(name);
        return id != null && BuiltInRegistries.class.getClassLoader()
                .getResource("assets/" + id.getNamespace() + "/" + folder + "/" + id.getPath() + ending) != null;
    }

    // ---------------------------------------------------------------- the files of the pack

    // ruby_sword is Ruby Sword
    private static String title(String name) {
        StringBuilder title = new StringBuilder();
        for (String word : name.split("_")) {
            if (word.isEmpty()) continue;
            if (!title.isEmpty()) title.append(' ');
            title.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return title.toString();
    }

    private static JsonObject model(String parent, String layer, String texture) {
        JsonObject layers = new JsonObject();
        layers.addProperty(layer, texture);
        JsonObject model = new JsonObject();
        model.addProperty("parent", parent);
        model.add("textures", layers);
        return model;
    }

    private static JsonObject item(String model) {
        JsonObject inner = new JsonObject();
        inner.addProperty("type", "minecraft:model");
        inner.addProperty("model", model);
        JsonObject item = new JsonObject();
        item.add("model", inner);
        return item;
    }

    // How the other block looks as it is placed by default, or null for one put together from parts, like a fence
    private static JsonObject look(TumsCustomContent.Custom custom) {
        String file = "assets/" + custom.base().getNamespace() + "/blockstates/" + custom.base().getPath() + ".json";
        try (InputStream in = BuiltInRegistries.class.getClassLoader().getResourceAsStream(file)) {
            if (in == null) return null;
            JsonObject states = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!states.has("variants")) return null;
            BlockState state = BuiltInRegistries.BLOCK.getValue(custom.base()).defaultBlockState();
            for (Map.Entry<String, JsonElement> variant : states.getAsJsonObject("variants").entrySet()) {
                if (!matches(state, variant.getKey())) continue;
                JsonElement look = variant.getValue();
                return (look instanceof JsonArray several ? several.get(0) : look).getAsJsonObject().deepCopy();
            }
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // a variant is written like facing=north,open=false
    private static boolean matches(BlockState state, String variant) {
        if (variant.isEmpty()) return true;
        for (String setting : variant.split(",")) {
            String[] parts = setting.split("=", 2);
            if (state.getProperties().stream().noneMatch(it -> it.getName().equals(parts[0]) && name(state, it).equals(parts[1]))) return false;
        }
        return true;
    }

    private static <T extends Comparable<T>> String name(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    void write() {
        if (names.isEmpty()) return;
        files.put("lang/en_us", names);
        Path assets = root.resolve("assets").resolve(NAMESPACE);
        try {
            for (Map.Entry<String, JsonObject> file : files.entrySet()) {
                Path path = assets.resolve(file.getKey() + ".json");
                Files.createDirectories(path.getParent());
                Files.writeString(path, file.getValue().toString());
            }
            for (Map.Entry<String, Path> picture : pictures.entrySet()) {
                Path to = assets.resolve("textures").resolve(picture.getKey() + ".png");
                Files.createDirectories(to.getParent());
                Files.copy(picture.getValue(), to, StandardCopyOption.REPLACE_EXISTING);
                // one that moves has a file with its settings
                Path settings = picture.getValue().resolveSibling(picture.getValue().getFileName() + ".mcmeta");
                Path settingsTo = to.resolveSibling(to.getFileName() + ".mcmeta");
                if (Files.isRegularFile(settings)) Files.copy(settings, settingsTo, StandardCopyOption.REPLACE_EXISTING);
                else Files.deleteIfExists(settingsTo);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void loadPacks(Consumer<Pack> packs) {
        if (names.isEmpty()) return;
        PackLocationInfo location = new PackLocationInfo("tums_custom", Component.literal("Tums scripts"), PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier resources = new Pack.ResourcesSupplier() {
            @Override
            public PackMetadataResources openMetadata(PackLocationInfo info) {
                return new PathPackResources(info, root);
            }

            @Override
            public Stream<PackResources> openResources(PackLocationInfo info, Pack.Metadata metadata) {
                return Stream.of(new PathPackResources(info, root));
            }
        };
        // at the bottom, so any other resource pack can change how these look
        packs.accept(new Pack(location, resources,
                new Pack.Metadata(Component.literal("What your scripts added"), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of()),
                new PackSelectionConfig(true, Pack.Position.BOTTOM, false)));
    }
}
