package net.tutla.tums.tusan.lexer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TusanLanguageRules { // this is the syntax register
    /// The rules with the pattern made of them. Never changed, so a script can be read while a rule is added
    public record Compiled(Pattern pattern, List<LexerRule> rules) {}

    private final List<LexerRule> RULES = new CopyOnWriteArrayList<>();
    private Compiled compiled = null;

    public synchronized void registerRule(LexerRule rule) {
        RULES.add(rule);
        compiled = null;
    }

    /// The rules as they are now
    public synchronized Compiled compiled() {
        if (compiled == null) {
            List<LexerRule> rules = List.copyOf(RULES);
            compiled = new Compiled(buildPattern(rules), rules);
        }
        return compiled;
    }

    private static Pattern buildPattern(List<LexerRule> rules) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rules.size(); i++) {
            LexerRule rule = rules.get(i);
            if (!sb.isEmpty()) sb.append("|");
            sb.append("(?<G").append(i).append(">(?:").append(rule.regex()).append("))");
        }
        // a comment runs from # to the end of the line. Strings are matched from their opening quote by
        // their own rule, so a # inside a string stays part of it
        sb.append("|(?<COMMENT>#[^\\r\\n]*)");
        sb.append("|(?<IDENTIFIER>[A-Za-z_][A-Za-z0-9_]*)");
        sb.append("|(?<WHITESPACE>[ \\t\\r\\n]+)");
        return Pattern.compile(sb.toString());
    }

    public Matcher match(CharSequence input) {
        return compiled().pattern().matcher(input);
    }

    public List<LexerRule> getRules(){
        return RULES;
    }
}
