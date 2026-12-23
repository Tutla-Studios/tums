package net.tutla.tums.tusan.lexer;

import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;

/// The lexer cuts a script into tokens before it runs. A rule tells it that a piece of text is a token of some type.
///
/// ```java
/// tusan.registerLexerRule(
///     new LexerRule(MyTokenType.HELLO, WordedPattern.makeOneWordPattern("hello"))
///         .setGroup(PrebuiltTusanTokenGroup.EFFECT)
/// );
/// ```
///
/// ## The type
///
/// Every rule makes tokens of one type. Types of your own go in an enum that implements `TokenType`:
///
/// ```java
/// import net.tutla.tums.tusan.lexer.TokenType;
///
/// public enum MyTokenType implements TokenType {
///     HELLO
/// }
/// ```
///
/// The types Tusan has itself are in `PrebuiltTusanTokenType`, and those of Tums in `TumsTokenType`.
///
/// ## The pattern
///
/// The pattern is a regular expression, like `"\\bhello\\b"`. [Patterns](https://wiki.tutla.net/tums/developer/lexer/patterns) has some for common cases. It must not have named groups that are already used: `G` with a number, `COMMENT`, `IDENTIFIER` and `WHITESPACE`.
///
/// Rules are tried in the order they were registered, and the first that matches wins. So a rule that is registered before Tums starts goes before the ones Tums adds, but after the Tusan defaults like `if` and `print`.
///
/// ## The group
///
/// With `setGroup` a token is in a group, which matters for two things:
///
/// - `linkNodeToStatement` can link a node to a whole group
/// - It tells what the word is in errors. Give the word an effect starts with `PrebuiltTusanTokenGroup.EFFECT`, and the other words of your effects `PrebuiltTusanTokenGroup.KEYWORD`
///
/// Without one the group is `NONE`. You can have groups of your own too, in an enum that implements `TokenGroup`.
///
/// A word with a rule is reserved in every script: it cannot be the name of a variable or function anymore. So pick words that are not likely to be used as names.
///
/// ## Methods
///
/// <!-- methods -->
///
/// @tums.title Lexer Rules
/// @tums.summary Teaching the lexer new words
public class LexerRule {
    /// The token type this rule makes
    public final TokenType type;
    /// The regex this rule matches
    public final String regex;
    /// The group the token is in, `NONE` unless set with `setGroup`
    public TokenGroup group= PrebuiltTusanTokenGroup.NONE;

    /// Creates a rule that turns text matching the regex into a token of this type
    public LexerRule(TokenType type, String regex) {
        this.type = type;
        this.regex = regex;
    }

    /// Puts the token in a group, and returns the rule so it can be chained
    public LexerRule setGroup(TokenGroup e) {
        this.group = e;
        return this;
    }

    /// Returns the token type this rule makes
    public TokenType type(){
        return type;
    }

    /// Returns the regex this rule matches
    public String regex(){
        return regex;
    }
}
