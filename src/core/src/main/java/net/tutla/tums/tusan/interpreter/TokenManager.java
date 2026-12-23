package net.tutla.tums.tusan.interpreter;

import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.TokenType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/// Parsing is reading the tokens after the word your node is for. It happens in `create()`, which takes no arguments: everything you need is in the fields `interpreter`, `ctx` and `token`.
///
/// ## Where you start and stop
///
/// There is always one *current token*.
///
/// - When `create()` is called, it is the first token **after** your word: for `print 5` it is the `5`. With `setDontSendNextToken(true)` in the [node's config](https://wiki.tutla.net/tums/developer/node#how-a-node-is-run) it is your word itself
/// - When `create()` is done, it has to be the **last** token of your line. The interpreter moves on to the next line from there
///
/// An `Expression` works the same way: it starts on the current token, and ends on the last token of the value.
///
/// ## An example
///
/// The node from [Getting started](https://wiki.tutla.net/tums/developer), for `hello "Bob" times 3`:
///
/// ```java
/// @Override
/// public HelloNode create() {
///     Object name = new Expression(ctx).create().value;                                 // "Bob"
///     interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.KEYWORD, "times");    // times
///     interpreter.tokenManager.nextToken();                                             // on to 3
///     Object times = new Expression(ctx).create().value;
///     if (!(times instanceof Number n)) {
///         interpreter.error("TypeError", "hello needs a number of times", null);
///         return this;
///     }
///     for (int i = 0; i < n.intValue(); i++) System.out.println("Hello " + name);
///     return this;
/// }
/// ```
///
/// 1. The current token is `"Bob"`. `Expression` reads the value, so names, sums and function calls all work there
/// 2. `expectToken` moves on to the next token, and stops the script with an error if it is not `times`
/// 3. `nextToken` moves on to the `3`
/// 4. The second `Expression` reads it, and ends on it. That is the last token of the line, so the node is done
///
/// ## Values
///
/// The `value` of an `Expression` is one of these Java types:
///
/// | In a script | In Java |
/// | --- | --- |
/// | Number | `Double` |
/// | Text | `String` |
/// | `true`, `false` | `Boolean` |
/// | `nothing` | `null` |
/// | List | `List` |
/// | TSON | `Map` |
/// | Player, entity, item, block | `TumsObject`, which is a `Variable`. The Minecraft object is the value of its `javaclass` property |
///
/// The `value` of a `Token` is the text in the script, so that of a `STRING` still has its quotes around it.
///
/// ## Errors
///
/// `interpreter.error(name, detail, notes)` prints an error that points at the current token, and stops the script by throwing a `ScriptError`. Do not catch it. The notes can be `null`.
///
/// ## Doing something in the game
///
/// Scripts run on threads of their own, where the game must not be touched. Read [Acting on the game](https://wiki.tutla.net/tums/developer/game) before you do.
///
/// ## TokenManager
///
/// It is in `interpreter.tokenManager`, and has these methods:
///
/// <!-- methods -->
///
/// @tums.title Parsing
/// @tums.summary Reading the arguments of your node
public class TokenManager {
    Interpreter interpreter;
    private List<Token> tokens;

    /// Creates a token manager for an interpreter. Every interpreter already has one in `interpreter.tokenManager`
    public TokenManager(Interpreter interpreter){
        this.interpreter = interpreter;
    }

    /// Gets next token without consuming it. At the end of the script that is the `ENDSCRIPT` again
    public Token getNextToken(){
        if (interpreter.pos >= tokens.size()-1){
            return tokens.getLast();
        } else {
            return tokens.get(interpreter.pos+1);
        }
    }

    /// Gets the current token
    public Token getCurrentToken(){
        return interpreter.currentToken;
    }

    /// Returns the next token and consumes it
    public Token nextToken(){
        if (interpreter.pos < tokens.size()-1){
            Token nxt = getNextToken();
            interpreter.pos++;
            interpreter.currentToken = tokens.get(interpreter.pos);
            return nxt;
        } else {
            interpreter.error("UnfinishedExpression", "Unfinished expression at ENDSCRIPT", null);
        }
        return null;
    }

    /// Expect the next token to be of a specific type (not group). If it doesn't match it calls an error
    public Token expectTokenType(TokenType token){
        Token nxt = nextToken();
        if (nxt.type == token){
            return nxt;
        } else {
            interpreter.error("UnexpectedToken", "Expected "+token.name()+" got "+nxt.type.name(), null);
            return null;
        }
    }

    /// Expect a token as is, if it doesnt match it calls an error
    public Token expectToken(TokenType token, String name){
        Token nxt = nextToken();
        if (nxt.type == token && nxt.value.equals(name)){
            return nxt;
        } else {
            interpreter.error("UnexpectedToken", "Expected "+token.name()+":"+name+" got "+nxt.type.name()+":"+nxt.value, null);
            return null;
        }
    }

    /// Expect the next token to match one of the `|` separated options, each a token type like `IDENTIFIER` or one with a value like `KEYWORD:item`, where the group will do too. If none match it calls an error
    public Token expectTokenClassic(String tokenTypes) {
        String[] types = tokenTypes.replace(" ", "").split("\\|");
        Token nextTkn = getNextToken();

        for (String t : types) {
            if (t.contains(":")) {
                String[] typeAndValue = t.split(":", 2);
                boolean kind = nextTkn.type.name().equalsIgnoreCase(typeAndValue[0])
                        || nextTkn.group != null && nextTkn.group.toString().equalsIgnoreCase(typeAndValue[0]);
                if (kind && typeAndValue[1].equals(nextTkn.value)) {
                    return nextToken();
                }
            } else {
                if (nextTkn.type.name().equalsIgnoreCase(t)) {
                    return nextToken();
                }
            }
        }

        if (Arrays.asList(types).contains("IDENTIFIER")) {
            interpreter.error("UnexpectedToken", "Expected token " + Arrays.toString(types) + ", got " + nextTkn,
                    List.of("Possible Fix: You might have entered a keyword as a variable name, try renaming it"));
        } else {
            interpreter.error("UnexpectedToken", "Expected token " + Arrays.toString(types) + ", got " + nextTkn, null);
        }

        return null;
    }

    /// Replaces the list of tokens
    public void setTokens(List<Token> tokens) {
        this.tokens = tokens;
    }

    /// Moves the tokens and this token manager over to another interpreter
    public List<Token> changeTokensParent(Interpreter interpreter){
        List<Token> s = new ArrayList<>();
        for (Token token : this.tokens){
            token.interpreter = interpreter;
            s.add(token);
        }
        this.interpreter = interpreter;
        return s;
    }

    // helper
    /// Get token at position
    public Token get(int pos){
        return tokens.get(pos);
    }

    /// Returns every token
    public List<Token> getAll(){
        return tokens;
    }

    /// Returns the number of tokens
    public int length(){
        return tokens.size();
    }

    /// Returns current position
    public int getPos(){
        return interpreter.pos;
    }
}
