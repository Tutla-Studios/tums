package net.tutla.tums.tusan.lexer;

import net.tutla.tums.tusan.interpreter.Interpreter;

/// A piece of a script, like a word, a number or a sign. The lexer makes them, with a [lexer rule](https://wiki.tutla.net/tums/developer/lexer/rules).
public class Token {

    /// What kind of token it is
    public TokenType type;
    /// The group of its lexer rule
    public TokenGroup group;
    /// The text in the script. That of a string has its quotes around it
    public String value;
    /// Whether it is the first one on its line
    public boolean startsLine = false;
    /// The interpreter it belongs to
    public Interpreter interpreter;

    /// Creates a token. It has no group until `setGroup`
    public Token(TokenType type, String value, Interpreter interpreter){
        this.type = type;
        this.value = value;
        this.interpreter = interpreter;
    }

    /// Returns the same token for another interpreter
    public Token copyFor(Interpreter interpreter){
        Token copy = new Token(type, value, interpreter).setGroup(group);
        copy.startsLine = startsLine;
        return copy;
    }

    /// The text in the script, for messages
    @Override
    public String toString(){
        return value.isEmpty() ? type.name() : value;
    }

    /// Puts the token in a group, and returns it
    public Token setGroup(TokenGroup group){
        this.group = group;
        return this;
    }
}
