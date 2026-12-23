package net.tutla.tums.tusan.lexer;

import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;

public class Lexer {

    private static final String WORD = "[A-Za-z_][A-Za-z0-9_]*";

    public String text;
    private final Interpreter interpreter;

    private TusanLanguageRules lang;

    private int pos = 0;
    private final StringBuilder currentToken = new StringBuilder();
    public List<Token> tokens = new ArrayList<>();

    // Keyword Definitions

    public final List<String> structures = Arrays.asList("if","on","loop","while", "function");
    public final List<String> effects = Arrays.asList("print", "set", "wait");
    public final List<String> keywords = Arrays.asList("of", "else", "elseif", "then", "to", "do", "as", "times", "items", "characters", "all", "by");
    public final List<String> timeReprs = Arrays.asList("milliseconds","seconds","minutes","hours","days","weeks","months","years","millisecond","second","minute","hour","day","week","month","year");
    public final List<String> types = Utils.getTypeNames();


    // event mappings are in tusan.Utils

    public Lexer(String text, Interpreter interpreter, TusanLanguageRules lang) {
        this.text = text;
        this.interpreter = interpreter;
        this.lang = lang;
    }

    private boolean newLine = true; // whether the next token is the first of its line

    private void register(TokenType name, String value, TokenGroup group) { // adds token
        // after 's any word is the name of a property, also one like end, if or health
        if (!tokens.isEmpty() && tokens.getLast().type == PrebuiltTusanTokenType.PROPERTY && value.matches(WORD)) {
            name = PrebuiltTusanTokenType.IDENTIFIER;
            group = PrebuiltTusanTokenGroup.IDENTIFIER;
        }
        Token token = new Token(name, value, interpreter).setGroup(group);
        token.startsLine = newLine;
        newLine = false;
        tokens.add(token);
        currentToken.setLength(0);
    }

    // characters between two tokens which no rule knows
    private void unknown(int from, int to) {
        String text = this.text.substring(from, to);
        // left by some editors: a mark at the start of the file, and other kinds of spaces
        if (text.chars().allMatch(c -> c == '\uFEFF' || Character.isWhitespace(c) || Character.isSpaceChar(c))) return;
        register(PrebuiltTusanTokenType.UNKNOWN, text.strip(), PrebuiltTusanTokenGroup.NONE);
    }

    public List<Token> classify() {
        TusanLanguageRules.Compiled rules = lang.compiled();
        Matcher matcher = rules.pattern().matcher(text);
        int done = 0;

        while (matcher.find()) {
            if (matcher.start() > done) unknown(done, matcher.start());
            done = matcher.end();
            boolean matched = false;
            for (int i = 0; i < rules.rules().size(); i++) {
                LexerRule rule = rules.rules().get(i);
                if (matcher.group("G" + i) != null) {
                    String value = matcher.group("G" + i);
                    register(rule.type(), value, rule.group);
                    matched = true;
                    break;
                }
            }

            // TODO: use lexerrules instead
            if (!matched) {
                if (matcher.group("IDENTIFIER") != null) {
                    String value = matcher.group("IDENTIFIER");
                    
                    if (keywords.contains(value)) {
                        register(PrebuiltTusanTokenType.KEYWORD, value, PrebuiltTusanTokenGroup.KEYWORD);
                    } else if (effects.contains(value)) {
                        register(PrebuiltTusanTokenType.EFFECT, value, PrebuiltTusanTokenGroup.EFFECT);
                    } else if (structures.contains(value)) {
                        register(PrebuiltTusanTokenType.STRUCTURE, value, PrebuiltTusanTokenGroup.STRUCTURE);
                    } else if (value.equals("end")) {
                        register(PrebuiltTusanTokenType.ENDSTRUCTURE, value, PrebuiltTusanTokenGroup.NONE);
                    } else if (Arrays.asList("return","break").contains(value)) {
                        register(PrebuiltTusanTokenType.BREAKSTRUCTURE, value, PrebuiltTusanTokenGroup.NONE);
                    } else if (types != null && types.contains(value)) {
                        register(PrebuiltTusanTokenType.TYPE, value, PrebuiltTusanTokenGroup.TYPE);
                    } else if (Utils.isEventType(value)) {
                        register(PrebuiltTusanTokenType.EVENT, value, PrebuiltTusanTokenGroup.EVENT);
                    } else if (timeReprs.contains(value)) {
                        String timeValue = value.endsWith("s") ?
                                value.substring(0, value.length() - 1) : value;
                        register(PrebuiltTusanTokenType.TIME, timeValue, PrebuiltTusanTokenGroup.NONE);
                    } else {
                        register(PrebuiltTusanTokenType.IDENTIFIER, value, PrebuiltTusanTokenGroup.IDENTIFIER);
                    }
                } else if (matcher.group("WHITESPACE") != null || matcher.group("COMMENT") != null) {
                    if (matcher.group().indexOf('\n') >= 0 || matcher.group().indexOf('\r') >= 0) newLine = true;
                }
            }
        }
        if (done < text.length()) unknown(done, text.length());

        register(PrebuiltTusanTokenType.ENDSCRIPT, "", PrebuiltTusanTokenGroup.NONE);
        return tokens;
    }
}
