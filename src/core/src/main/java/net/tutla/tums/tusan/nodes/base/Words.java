package net.tutla.tums.tusan.nodes.base;

import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.lexer.LexerRule;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.List;

/** The errors for mixing up names (of variables and functions) with the words the language keeps for itself. */
public final class Words {
    private static final String WORD = "[A-Za-z_][A-Za-z0-9_]*";

    private Words() {}

    /** @return what the language uses this word for, like "an effect", or null if it is not one of its words */
    public static String reserved(Token token) {
        if (token.type == PrebuiltTusanTokenType.IDENTIFIER || !token.value.matches(WORD)) return null;
        if (token.group == PrebuiltTusanTokenGroup.EFFECT) return "an effect";
        if (token.group == PrebuiltTusanTokenGroup.EVENT) return "an event";
        if (token.group == PrebuiltTusanTokenGroup.TYPE) return "a type";
        if (token.type == PrebuiltTusanTokenType.TIME) return "a unit of time";
        if (token.type == PrebuiltTusanTokenType.CONSTANT) return "the name of something in the game";
        return "a keyword";
    }

    /** Stops the script unless the token can be a name. @param use what for, like "the name of a function" */
    public static void checkName(Interpreter interpreter, Token token, String use) {
        String reserved = reserved(token);
        if (reserved == null) return;
        interpreter.error("ReservedWord", token.value + " is " + reserved + ", so it cannot be " + use,
                List.of("Pick another name. A longer one like my_" + token.value + " is fine"));
    }

    /** Stops the script unless the token can be the name of a variable */
    public static void checkVariable(Interpreter interpreter, Token token) {
        checkName(interpreter, token, "the name of a variable");
        if (token.type == PrebuiltTusanTokenType.ENDSCRIPT) {
            interpreter.error("UnfinishedExpression", "The script ends where the name of a variable should be", null);
        }
        if (token.type != PrebuiltTusanTokenType.IDENTIFIER || !token.value.matches(WORD)) {
            interpreter.error("SyntaxError", token + " cannot be the name of a variable", List.of("A name starts with a letter or _"));
        }
    }

    /** Stops the script, as a line starts with this token where there has to be an effect */
    public static void notAnEffect(Interpreter interpreter, Token token) {
        String word = token.value;
        String reserved = reserved(token);
        String error;
        List<String> notes = null;
        if (token.type == PrebuiltTusanTokenType.STRING || token.type == PrebuiltTusanTokenType.NUMBER) {
            error = word + " is a value, not an effect";
            notes = List.of("It may belong to the line before, with something missing between them, like a + or a comma");
        } else if (reserved != null) {
            error = word + " is " + reserved + ", not an effect";
        } else if (interpreter.data.funcs.containsKey(word)) {
            error = word + " is a function, not an effect";
            notes = List.of("Call it with brackets: " + word + "(...)");
        } else if (interpreter.data.hasVar(word)) {
            error = word + " is a variable, not an effect";
            notes = List.of("To change it write: set " + word + " to ...");
        } else {
            error = "There is no effect called " + word;
            String close = closest(interpreter, word);
            if (close != null) notes = List.of("Did you mean " + close + "?");
        }
        interpreter.error("UnknownEffect", error, notes);
    }

    // the effect with the fewest letters different, if that is few enough to be a typing mistake
    private static String closest(Interpreter interpreter, String word) {
        String best = null;
        int fewest = word.length() <= 4 ? 2 : 3;
        for (LexerRule rule : interpreter.getTusan().getLang().getRules()) {
            if (rule.group != PrebuiltTusanTokenGroup.EFFECT) continue;
            String effect = rule.regex().replace("\\b", "");
            int distance = distance(word.toLowerCase(), effect);
            if (effect.matches(WORD) && distance < fewest) {
                fewest = distance;
                best = effect;
            }
        }
        return best;
    }

    // how many letters have to be added, removed or replaced to get from one to the other
    private static int distance(String a, String b) {
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) row[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int replaced = diagonal + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                diagonal = row[j];
                row[j] = Math.min(replaced, Math.min(row[j], row[j - 1]) + 1);
            }
        }
        return row[b.length()];
    }
}
