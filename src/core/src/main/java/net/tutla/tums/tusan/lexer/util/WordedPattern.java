package net.tutla.tums.tusan.lexer.util;

import java.util.List;

/// A [lexer rule](https://wiki.tutla.net/tums/developer/lexer/rules) matches its token with a regular expression. Write one yourself, or let `WordedPattern` make it:
///
/// | Call | Matches | Pattern |
/// | --- | --- | --- |
/// | `makeOneWordPattern("hello")` | The word `hello`, but not `hello_there` | `\bhello\b` |
/// | `makeWordedPattern(List.of("yes", "no"))` | The word `yes` or `no` | `\b(yes\|no)\b` |
/// | `makeSpecialCharacterPattern('?')` | The sign `?` | `\?` |
///
/// <!-- methods -->
///
/// @tums.title Patterns
/// @tums.summary Patterns for lexer rules
public class WordedPattern {
    /// Pattern for one word tokens
    public static String makeOneWordPattern(String word){
        return "\\b"+word+"\\b";
    }
    /// Pattern for multiple words for tokens
    public static String makeWordedPattern(List<String> keywords){
        StringBuilder str = new StringBuilder("\\b(");

        int looper = 0;
        for (String e : keywords){
            str.append(e);
            if (looper+1 != keywords.size()){
                str.append("|");
            }
            looper++;
        }
        str.append(")\\b");
        return str.toString();
    }

    /// Pattern for special characters, like `<`, `>` or `!` (or letters if your boring)
    public static String makeSpecialCharacterPattern(char e){
        return "\\"+e;
    }
}
