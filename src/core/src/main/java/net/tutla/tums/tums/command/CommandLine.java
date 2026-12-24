package net.tutla.tums.tums.command;

import java.util.ArrayList;
import java.util.List;

/** What was typed, cut into words. Text in double quotes is one word, with {@code \"} for a quote inside of it */
final class CommandLine {
    /**
     * @param text   the word without its quotes
     * @param start  where it starts in what was typed
     * @param quoted whether it starts with a quote
     * @param open   whether that quote has no end
     */
    record Word(String text, int start, boolean quoted, boolean open) {}

    final String typed;
    /** There is always a last one, which is empty after a space: the one that is still being typed */
    final List<Word> words = new ArrayList<>();

    CommandLine(String typed) {
        this.typed = typed;
        int i = 0;
        while (true) {
            while (i < typed.length() && Character.isWhitespace(typed.charAt(i))) i++;
            int start = i;
            StringBuilder text = new StringBuilder();
            boolean quoted = i < typed.length() && typed.charAt(i) == '"';
            boolean open = quoted;
            if (quoted) i++;
            for (; i < typed.length(); i++) {
                char c = typed.charAt(i);
                if (open && c == '\\' && i + 1 < typed.length() && (typed.charAt(i + 1) == '"' || typed.charAt(i + 1) == '\\')) {
                    text.append(typed.charAt(++i));
                } else if (open && c == '"') {
                    open = false;
                } else if (!open && Character.isWhitespace(c)) {
                    break;
                } else {
                    text.append(c);
                }
            }
            words.add(new Word(text.toString(), start, quoted, open));
            if (i >= typed.length()) return;
        }
    }

    /** The words that are there: without the last one if nothing of it is typed yet */
    List<Word> finished() {
        Word last = words.getLast();
        return last.text.isEmpty() && !last.quoted ? words.subList(0, words.size() - 1) : words;
    }

    /** A text as it has to be typed to be one word */
    static String quote(String text) {
        boolean plain = !text.isEmpty() && !text.startsWith("\"") && text.chars().noneMatch(Character::isWhitespace);
        return plain ? text : quoted(text);
    }

    static String quoted(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
