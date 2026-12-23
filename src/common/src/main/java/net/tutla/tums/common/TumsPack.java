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

import net.tutla.tums.common.TumsLooks.LookException;

import java.io.IOException;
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
            e.printStackTrace(); // then there are no pictures in it either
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
            if (custom.kind() == Blueprint.Kind.BLOCK) addBlock(custom); // it has no look at all without
            return e.getMessage();
        } catch (RuntimeException e) {
            e.printStackTrace();
            if (custom.kind() == Blueprint.Kind.BLOCK) addBlock(custom.name(), "minecraft:block/stone");
            return "The game cannot show " + custom.name() + ": " + e;
        }
    }

    private void addLook(TumsCustomContent.Custom custom, String textureText, String modelText) throws LookException {
        String name = custom.name();
        Path picture = textureText == null ? null : file(textureText, "picture");
        if (picture == null && modelText == null && custom.kind() != Blueprint.Kind.ENTITY) {
            Path own = textures.resolve(name + ".png");
            if (Files.isRegularFile(own)) picture = own;
        }
        if (picture != null) TumsLooks.checkPicture(picture);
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
                if (modelFile != null) {
                    files.put("models/block/" + name, model(modelFile, picture, "block/" + name));
                } else if (picture != null) {
                    files.put("models/block/" + name, model("minecraft:block/cube_all", "all", texture("block/" + name, picture)));
                } else {
                    if (!addBlock(custom)) {
                        throw new LookException(custom.base() + " has no model that can be used for " + name
                                + ". Give it one of its own, or a texture, like create custom block \"" + name + "\" from ... texture \"" + name + ".png\"");
                    }
                    return;
                }
                addBlock(name, NAMESPACE + ":block/" + name);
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

    /** @param model the name of the model for the block and for its item */
    private void addBlock(String name, String model) {
        JsonObject look = new JsonObject();
        look.addProperty("model", model);
        addBlock(name, List.of(look), item(model));
    }

    // it only has one state, so every part is always there
    private void addBlock(String name, List<JsonElement> looks, JsonObject item) {
        JsonArray parts = new JsonArray();
        for (JsonElement look : looks) {
            JsonObject part = new JsonObject();
            part.add("apply", look);
            parts.add(part);
        }
        JsonObject states = new JsonObject();
        states.add("multipart", parts);
        files.put("blockstates/" + name, states);
        files.put("items/" + name, item);
    }

    /**
     * Makes a block look like the one it is made from.
     *
     * @return false if that one has no model, like a chest or water. It is a whole block then, with the texture of the other's particles
     */
    private boolean addBlock(TumsCustomContent.Custom custom) {
        List<JsonElement> looks = looks(custom);
        if (looks.stream().noneMatch(look -> TumsLooks.isDrawn(modelOf(look)))) {
            String particle = looks.isEmpty() ? null : TumsLooks.particle(modelOf(looks.getFirst()));
            files.put("models/block/" + custom.name(), model("minecraft:block/cube_all", "all",
                    particle == null || !particle.contains("block/") ? "minecraft:block/stone" : particle)); // no pictures of items on a block
            addBlock(custom.name(), NAMESPACE + ":block/" + custom.name());
            return false;
        }
        // its item can look different, like that of a fence or a door
        JsonObject item = TumsLooks.ofGame(BuiltInRegistries.ITEM.getKey(BuiltInRegistries.BLOCK.getValue(custom.base()).asItem()).toString(), "items");
        addBlock(custom.name(), looks, item != null ? item : item(modelOf(looks.getFirst())));
        return true;
    }

    private static String modelOf(JsonElement look) {
        return (look instanceof JsonArray several ? several.get(0) : look).getAsJsonObject().get("model").getAsString();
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
            TumsLooks.checkPicture(found);
            if (!used.containsKey(found)) used.put(found, texture(used.isEmpty() ? path : path + "_" + used.size(), found));
            if (settings != null) settings.addProperty("sprite", used.get(found));
            else slot.setValue(new JsonPrimitive(used.get(found)));
        }
        if (picture != null && used.isEmpty()) {
            throw new LookException("The model " + file.getFileName() + " has no textures, so there is nothing to use the picture for");
        }
        if (!slots.isEmpty() && !slots.has("particle")) slots.add("particle", slots.entrySet().iterator().next().getValue()); // when it breaks
        if (model.has("parent")) {
            if (!(model.get("parent") instanceof JsonPrimitive text) || !text.isString()) {
                throw new LookException("The parent of the model " + file.getFileName() + " has to be the name of another model, in quotes");
            }
            String parent = text.getAsString();
            if (!parent.contains("builtin/") && !gameHas(parent, "models", ".json")) {
                throw new LookException("The model " + file.getFileName() + " is made from the model " + parent + ", which the game does not have");
            }
        }
        TumsLooks.checkModel(model, file);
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
        return title.isEmpty() ? name : title.toString();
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

    // How the other block looks as it is placed by default, in one part or several, like a fence. Empty if that is unknown
    private static List<JsonElement> looks(TumsCustomContent.Custom custom) {
        JsonObject states = TumsLooks.ofGame(custom.base().toString(), "blockstates");
        if (states == null) return List.of();
        BlockState state = BuiltInRegistries.BLOCK.getValue(custom.base()).defaultBlockState();
        if (states.get("variants") instanceof JsonObject variants) {
            for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
                if (matches(state, variant.getKey())) return List.of(variant.getValue());
            }
            return List.of();
        }
        List<JsonElement> parts = new ArrayList<>();
        if (states.get("multipart") instanceof JsonArray all) {
            for (JsonElement each : all) {
                JsonObject part = each.getAsJsonObject();
                if (part.get("when") == null || applies(state, part.getAsJsonObject("when"))) parts.add(part.get("apply"));
            }
            // one that only has parts next to other blocks
            if (parts.isEmpty() && !all.isEmpty()) parts.add(all.get(0).getAsJsonObject().get("apply"));
        }
        return parts;
    }

    // when a part is there: {"north": "low|tall", "up": "true"}, or several of those in OR or AND
    private static boolean applies(BlockState state, JsonObject when) {
        for (Map.Entry<String, JsonElement> condition : when.entrySet()) {
            boolean yes = switch (condition.getKey()) {
                case "OR" -> condition.getValue().getAsJsonArray().asList().stream().anyMatch(one -> applies(state, one.getAsJsonObject()));
                case "AND" -> condition.getValue().getAsJsonArray().asList().stream().allMatch(one -> applies(state, one.getAsJsonObject()));
                default -> {
                    String wanted = condition.getValue().getAsString();
                    boolean not = wanted.startsWith("!");
                    yield not != Arrays.stream((not ? wanted.substring(1) : wanted).split("\\|"))
                            .anyMatch(value -> matches(state, condition.getKey() + "=" + value));
                }
            };
            if (!yes) return false;
        }
        return true;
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

    /** @return what went wrong, or null */
    String write() {
        if (names.isEmpty()) return null;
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
                Path settings = TumsLooks.settings(picture.getValue());
                Path settingsTo = to.resolveSibling(to.getFileName() + ".mcmeta");
                if (Files.isRegularFile(settings)) Files.copy(settings, settingsTo, StandardCopyOption.REPLACE_EXISTING);
                else Files.deleteIfExists(settingsTo);
            }
            return null;
        } catch (IOException e) {
            unwritten = true;
            return "Could not write how it looks to " + root + ": " + e;
        }
    }

    private boolean unwritten = false;

    @Override
    public void loadPacks(Consumer<Pack> packs) {
        if (names.isEmpty() || unwritten) return;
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
