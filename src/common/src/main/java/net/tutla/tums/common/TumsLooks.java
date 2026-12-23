package net.tutla.tums.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Reads pictures and models as the game will, which only shows a pink and black look for one it cannot read. Uses
 * client-only Minecraft classes, so nothing may touch this class on a dedicated server.
 */
final class TumsLooks {
    /** A mistake in how a script says something looks. The message is for its author */
    static final class LookException extends Exception {
        LookException(String message) {
            super(message);
        }
    }

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}; // every one starts with this
    private static final int MAX_PICTURE_SIZE = 16384;
    private static final int MAX_PARENTS = 50;

    private TumsLooks() {}

    // ---------------------------------------------------------------- pictures

    /** The file with how a picture moves */
    static Path settings(Path picture) {
        return picture.resolveSibling(picture.getFileName() + ".mcmeta");
    }

    static void checkPicture(Path file) throws LookException {
        byte[] all;
        try {
            all = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new LookException("Could not read " + file + ": " + e);
        }
        if (all.length < PNG.length || !Arrays.equals(all, 0, PNG.length, PNG, 0, PNG.length)) {
            throw new LookException(file + " is not a PNG picture");
        }
        int[] size = readPicture(all);
        if (size == null) throw new LookException("The picture " + file + " is broken or cut off");
        if (Files.isRegularFile(settings(file))) checkSettings(settings(file), size[0], size[1]);
    }

    /** @return the width and height, or null if it cannot be shown */
    private static int[] readPicture(byte[] all) {
        ByteBuffer in = ByteBuffer.wrap(all).position(PNG.length);
        int width = 0, height = 0, bitsPerPixel = 0;
        boolean interlaced = false;
        ByteArrayOutputStream pixels = new ByteArrayOutputStream();
        while (in.remaining() >= 12) {
            int length = in.getInt();
            byte[] name = new byte[4];
            in.get(name);
            if (length < 0 || in.remaining() < length + 4L) return null;
            int start = in.position();
            switch (new String(name, StandardCharsets.US_ASCII)) {
                case "IHDR" -> {
                    if (length < 13) return null;
                    width = in.getInt();
                    height = in.getInt();
                    int depth = in.get();
                    int channels = switch (in.get()) {
                        case 0, 3 -> 1;
                        case 2 -> 3;
                        case 4 -> 2;
                        case 6 -> 4;
                        default -> 0;
                    };
                    bitsPerPixel = depth * channels;
                    interlaced = in.get(start + 12) != 0;
                    if (width < 1 || height < 1 || width > MAX_PICTURE_SIZE || height > MAX_PICTURE_SIZE || bitsPerPixel < 1) return null;
                }
                case "IDAT" -> pixels.write(all, start, length);
                case "IEND" -> {
                    long needed = ((long) width * bitsPerPixel + 7) / 8 * height + (interlaced ? 0 : height);
                    return width > 0 && unpacks(pixels.toByteArray(), needed) ? new int[]{width, height} : null;
                }
                default -> {}
            }
            in.position(start + length + 4); // and the checksum
        }
        return null;
    }

    private static boolean unpacks(byte[] packed, long needed) {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(packed);
            byte[] buffer = new byte[1 << 16];
            long size = 0;
            while (!inflater.finished()) {
                int read = inflater.inflate(buffer);
                if (read == 0 && (inflater.needsInput() || inflater.needsDictionary())) break;
                size += read;
            }
            return size >= needed;
        } catch (DataFormatException e) {
            return false;
        } finally {
            inflater.end();
        }
    }

    private static void checkSettings(Path file, int width, int height) throws LookException {
        try {
            JsonObject settings = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (!settings.has("animation")) return;
            AnimationMetadataSection animation = AnimationMetadataSection.CODEC.parse(JsonOps.INSTANCE, settings.get("animation"))
                    .getOrThrow(IllegalArgumentException::new);
            FrameSize frame = animation.calculateFrameSize(width, height);
            if (width % frame.width() != 0 || height % frame.height() != 0) {
                throw new LookException("The picture of " + file + " is " + width + " by " + height + ", which cannot be divided in frames of "
                        + frame.width() + " by " + frame.height());
            }
        } catch (IOException | RuntimeException e) {
            throw new LookException(file + " does not say how a picture moves in a way the game can read: " + reason(e));
        }
    }

    private static String reason(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? cause.toString() : cause.getMessage();
    }

    // ---------------------------------------------------------------- models

    /** @param file where it is from, for messages */
    static void checkModel(JsonObject model, Path file) throws LookException {
        if (model.has("loader")) return; // another mod reads it
        try {
            CuboidModel.fromStream(new StringReader(model.toString()));
        } catch (RuntimeException e) {
            throw new LookException("The game cannot read the model " + file + ": " + reason(e));
        }
        Drawn drawn = drawn(model);
        if (drawn.elements == null) {
            if (drawn.flat && !drawn.has("layer0")) {
                throw new LookException("The model " + file.getFileName() + " needs a picture for layer0 in its textures");
            }
            return;
        }
        for (JsonElement element : drawn.elements) {
            if (!(element.getAsJsonObject().get("faces") instanceof JsonObject faces)) continue;
            for (Map.Entry<String, JsonElement> face : faces.entrySet()) {
                String slot = face.getValue().getAsJsonObject().get("texture").getAsString();
                if (!drawn.has(slot.startsWith("#") ? slot.substring(1) : slot)) {
                    throw new LookException("The model " + file.getFileName() + " uses the texture " + slot + ", which is not in its textures");
                }
            }
        }
    }

    /** Whether a model of the game's shows anything. What a chest or water looks like is not in its model */
    static boolean isDrawn(String name) {
        JsonObject model = ofGame(name, "models");
        if (model == null) return false;
        Drawn drawn = drawn(model);
        return drawn.flat || drawn.elements != null && !drawn.elements.isEmpty();
    }

    /** The texture for its particles, or null */
    static String particle(String name) {
        JsonObject model = ofGame(name, "models");
        return model == null ? null : drawn(model).find("particle");
    }

    /**
     * What a model shows, with what it has from its parents.
     *
     * @param elements its parts, or null if it has none
     * @param flat     whether it is made out of a picture, like most items
     */
    private record Drawn(Map<String, String> textures, JsonArray elements, boolean flat) {
        String find(String slot) {
            String value = textures.get(slot);
            for (int i = 0; i < textures.size() && value != null && value.startsWith("#"); i++) value = textures.get(value.substring(1));
            return value == null || value.startsWith("#") ? null : value;
        }

        boolean has(String slot) {
            return find(slot) != null;
        }
    }

    private static Drawn drawn(JsonObject model) {
        Map<String, String> textures = new LinkedHashMap<>();
        JsonArray elements = null;
        for (int i = 0; model != null && i < MAX_PARENTS; i++) {
            if (model.get("textures") instanceof JsonObject slots) {
                slots.entrySet().forEach(slot -> {
                    JsonElement value = slot.getValue() instanceof JsonObject settings ? settings.get("sprite") : slot.getValue();
                    if (value != null && value.isJsonPrimitive()) textures.putIfAbsent(slot.getKey(), value.getAsString());
                });
            }
            if (elements == null && model.get("elements") instanceof JsonArray own) elements = own;
            if (!(model.get("parent") instanceof JsonElement parent) || !parent.isJsonPrimitive()) break;
            if (parent.getAsString().endsWith("builtin/generated")) return new Drawn(textures, elements, elements == null);
            model = ofGame(parent.getAsString(), "models");
        }
        return new Drawn(textures, elements, false);
    }

    /** One of the game's own files, or null */
    static JsonObject ofGame(String name, String folder) {
        Identifier id = Identifier.tryParse(name);
        if (id == null) return null;
        String file = "assets/" + id.getNamespace() + "/" + folder + "/" + id.getPath() + ".json";
        try (InputStream in = BuiltInRegistries.class.getClassLoader().getResourceAsStream(file)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | JsonParseException | IllegalStateException e) {
            return null;
        }
    }
}
