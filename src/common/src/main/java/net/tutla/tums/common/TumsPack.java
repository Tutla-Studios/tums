package net.tutla.tums.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The resource pack with the names and looks of what scripts add with {@code create custom}. Written to
 * {@code tums/generated} every time the game starts, with the pictures from {@code tums/textures} in it.
 */
public final class TumsPack implements RepositorySource {
    private static final String NAMESPACE = CustomContent.NAMESPACE;

    private final Path textures;
    private final Path root;
    private final Map<String, JsonObject> files = new LinkedHashMap<>();
    private final JsonObject names = new JsonObject();

    TumsPack(Path tumsDir) {
        textures = tumsDir.resolve("textures");
        root = tumsDir.resolve("generated");
        try {
            Files.createDirectories(textures);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    boolean hasTexture(String name) {
        return Files.isRegularFile(textures.resolve(name + ".png"));
    }

    void add(TumsCustomContent.Custom custom) {
        String name = custom.name();
        names.addProperty(custom.kind().name().toLowerCase() + "." + NAMESPACE + "." + name, title(name));
        switch (custom.kind()) {
            case ITEM -> {
                if (!hasTexture(name)) return; // it uses the model of the other
                String base = custom.base().getPath();
                boolean tool = base.matches(".*_(sword|axe|pickaxe|shovel|hoe|spear)|stick|mace");
                files.put("models/item/" + name, model("minecraft:item/" + (tool ? "handheld" : "generated"), "layer0", "item/" + name));
                files.put("items/" + name, item(NAMESPACE + ":item/" + name));
            }
            case BLOCK -> {
                JsonObject look = hasTexture(name) ? null : look(custom);
                if (look == null) {
                    look = new JsonObject();
                    look.addProperty("model", NAMESPACE + ":block/" + name);
                    files.put("models/block/" + name, model("minecraft:block/cube_all", "all", "block/" + name));
                }
                JsonObject variants = new JsonObject();
                variants.add("", look);
                JsonObject states = new JsonObject();
                states.add("variants", variants);
                files.put("blockstates/" + name, states);
                files.put("items/" + name, item(look.get("model").getAsString()));
            }
            case ENTITY -> {}
        }
    }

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
        layers.addProperty(layer, NAMESPACE + ":" + texture);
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
                for (String kind : List.of("item", "block")) {
                    String name = path.getFileName().toString().replace(".json", "");
                    if (!file.getKey().equals("models/" + kind + "/" + name) || !hasTexture(name)) continue;
                    Path texture = assets.resolve("textures").resolve(kind).resolve(name + ".png");
                    Files.createDirectories(texture.getParent());
                    Files.copy(textures.resolve(name + ".png"), texture, StandardCopyOption.REPLACE_EXISTING);
                }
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
