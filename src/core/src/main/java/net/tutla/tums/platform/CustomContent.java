package net.tutla.tums.platform;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.tums.TumsTokenType;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.lang.Tusan;
import net.tutla.tums.tusan.lexer.Lexer;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * The items, blocks and entities scripts add to the game with {@code create custom}. The game only takes new ones
 * while it starts, before any script has run, so they are looked up in the text of the scripts.
 */
public interface CustomContent {
    String NAMESPACE = "tums";

    /** @return why the game does not have it or cannot show it as the script says, or null if all is well */
    String problem(Blueprint.Kind kind, String name);

    /**
     * @param base    the id of what it is made from, or null if the script does not say
     * @param texture the picture as the script writes it, which is a path from the scripts folder, or null
     * @param model   the same for its model
     */
    record Declaration(Blueprint.Kind kind, String name, String base, String texture, String model) {}

    static Blueprint.Kind kind(Token token) {
        if (token.type == TumsTokenType.ITEM) return Blueprint.Kind.ITEM;
        if (token.type == TumsTokenType.BLOCK) return Blueprint.Kind.BLOCK;
        if (token.type == TumsTokenType.ENTITY) return Blueprint.Kind.ENTITY;
        return null;
    }

    static boolean isName(String name) {
        return name.matches("[a-z0-9_]+");
    }

    /** @return the id written there, or null if it is neither text nor a name like ITEM_DIAMOND */
    static String base(Token token) {
        if (token.type == PrebuiltTusanTokenType.STRING) {
            String id = Utils.unquote(token.value).strip().toLowerCase(Locale.ROOT);
            return id.contains(":") ? id : "minecraft:" + id;
        }
        if (token.type != PrebuiltTusanTokenType.CONSTANT) return null;
        return "minecraft:" + token.value.substring(token.value.indexOf('_') + 1).toLowerCase(Locale.ROOT);
    }

    /** Every {@code create custom} in the scripts of a folder */
    static List<Declaration> find(Path scripts, Tusan language) {
        List<Declaration> found = new ArrayList<>();
        try (Stream<Path> files = Files.list(scripts)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                try {
                    find(new Lexer(Files.readString(file), null, language.getLang()).classify(), found);
                } catch (IOException e) {
                    System.out.println("Tums could not read " + file + ": " + e); // running it says so too
                }
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return found;
    }

    private static void find(List<Token> tokens, List<Declaration> found) {
        for (int i = 0; i + 3 < tokens.size(); i++) {
            if (tokens.get(i).type != TumsTokenType.CREATE || tokens.get(i + 1).type != TumsTokenType.CUSTOM) continue;
            Blueprint.Kind kind = kind(tokens.get(i + 2));
            Token name = tokens.get(i + 3);
            if (kind == null || name.type != PrebuiltTusanTokenType.STRING || !isName(Utils.unquote(name.value))) continue;
            int at = i + 4;
            String base = null, texture = null, model = null;
            if (at + 1 < tokens.size() && tokens.get(at).type == TumsTokenType.FROM) {
                base = base(tokens.get(at + 1));
                at += 2;
            }
            for (; at + 1 < tokens.size() && tokens.get(at + 1).type == PrebuiltTusanTokenType.STRING; at += 2) {
                String path = Utils.unquote(tokens.get(at + 1).value);
                if (tokens.get(at).type == TumsTokenType.TEXTURE) texture = path;
                else if (tokens.get(at).type == TumsTokenType.MODEL) model = path;
                else break;
            }
            found.add(new Declaration(kind, Utils.unquote(name.value), base, texture, model));
        }
    }
}
