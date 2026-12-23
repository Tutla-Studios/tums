package net.tutla.tums.tusan.nodes.base.function;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.Types;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.interpreter.TokenManager;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.base.Words;
import net.tutla.tums.tusan.nodes.expression.Expression;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/// A function is a piece of script with a name, to use as often as you like:
///
/// ```lua
/// function add(a, b):
///     return a + b
/// end
///
/// print add(3, 2)             # 5.0
/// ```
///
/// Do not forget the `:` after the brackets. They have to be there without parameters too: `function hello():`, and `hello()` to call it.
///
/// A function has to be further up in the script than the line that calls it. An event can use all of them, as it only runs once the whole script has.
///
/// ## Giving back a value
///
/// `return [value]` ends the function and gives the value back. `return` on its own, or a function without one, gives `nothing`.
///
/// The value has to be on the same line as `return`.
///
/// Outside of a function `return` ends the script, or that run of the event.
///
/// ## Parameters
///
/// Parameters are separated with commas. When calling, give them in the same order:
///
/// ```lua
/// function greet(name: STRING, greeting = "Hello"):
///     print greeting + ", " + name
/// end
///
/// greet("Bob")                    # Hello, Bob
/// greet("Bob", greeting = "Hi")   # Hi, Bob
/// ```
///
/// - A parameter with `= [value]` can be left out, and is that value then. These go last
/// - Give one of those by its name, and one without a `=` never by its name
/// - `: STRING` after the name means only that type is accepted, anything else is a `TypeError`. The types are `NUMBER`, `STRING`, `BOOL`, `NOTHING`, `LIST`, `TSON` and `ANY`. Without one everything is accepted
/// - A player, an entity, an item or a block has no type of its own, so leave it out or use `ANY`
/// - A type can go together with a default of that type, or `nothing`: `amount: NUMBER = 1`
/// - Every call gets a new copy of a default, so changing a list in it does not change the next call
///
/// ## Variables in a function
///
/// A function can use and change the variables of its script. Its parameters, and variables it makes itself, are its own and gone when it ends.
///
/// ```lua
/// set total to 0
/// function count(amount):
///     set total to total + amount
/// end
/// count(5)
/// print total                 # 5.0
/// ```
///
/// A function can call itself.
///
/// @tums.title Functions
/// @tums.summary Making and calling functions, with parameters and return values
/// @tums.structure function [name]([parameters]):\n    ...\nend
/// @tums.does Makes a function. Call it with `[name](...)`
public class FunctionNode extends Node { // named this way to avoid any conflicts
    private String name;
    public List<FunctionParameter> parameters = new ArrayList<>();
    public Interpreter functionInterpreter = new Interpreter(ctx.getTusan());

    public FunctionNode(TusanContext ctx){
        super(ctx);
    }

    public FunctionNode create(){
        // function name(a, b: NUMBER, c = 1):
        Token nameToken = interpreter.currentToken;
        Words.checkName(interpreter, nameToken, "the name of a function");
        if (nameToken.type != PrebuiltTusanTokenType.IDENTIFIER){
            interpreter.error("SyntaxError", "Expected the function's name after function, got " + describe(nameToken), null);
        }
        name = nameToken.value;
        if (interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.LEFT_PAR){
            interpreter.error("SyntaxError", "Expected ( after the function name " + name + ", got " + describe(interpreter.tokenManager.getNextToken()), null);
        }
        interpreter.tokenManager.nextToken();

        boolean optionalSeen = false;
        if (interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.RIGHT_PAR){
            while (true){
                Token parameterToken = interpreter.tokenManager.nextToken();
                Words.checkName(interpreter, parameterToken, "the name of a parameter");
                if (parameterToken.type != PrebuiltTusanTokenType.IDENTIFIER){
                    interpreter.error("SyntaxError", "Expected a parameter name in " + name + "(), got " + describe(parameterToken), null);
                }
                String parameterName = parameterToken.value;
                if (parameters.stream().anyMatch(p -> p.name.equals(parameterName))){
                    interpreter.error("SyntaxError", name + "() has two parameters called " + parameterName, null);
                }
                FunctionParameter parameter = new FunctionParameter(parameterName);

                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.COLON){
                    interpreter.tokenManager.nextToken();
                    parameter.setType(Utils.getTypeFromName(interpreter.tokenManager.nextToken()));
                } else {
                    parameter.setType(Types.ANY);
                }

                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.EQUAL){
                    optionalSeen = true;
                    interpreter.tokenManager.nextToken();
                    interpreter.tokenManager.nextToken();
                    parameter.setFallback(new Expression(ctx).create().value);
                    Types given = Utils.getTypeOfValue(parameter.fallback);
                    // nothing is fine for any type: the parameter was left out
                    if (parameter.type != Types.ANY && given != Types.NOTHING && given != parameter.type){
                        interpreter.error("TypeError", "The default of " + parameterName + " in " + name + "() is not a " + parameter.type.name(), null);
                    }
                } else if (optionalSeen){
                    interpreter.error("SyntaxError", "You cannot use required parameters after optional parameters", Arrays.asList("Move the optional parameters to the end of the function"));
                } else {
                    parameter.setFallback(null);
                    parameter.setRequired(true);
                }
                parameters.add(parameter);

                Token after = interpreter.tokenManager.getNextToken();
                if (after.type == PrebuiltTusanTokenType.COMMA){
                    interpreter.tokenManager.nextToken();
                    if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.RIGHT_PAR){
                        interpreter.error("SyntaxError", "Expected another parameter after the last , in " + name + "()", List.of("Remove the , before the )"));
                    }
                } else if (after.type == PrebuiltTusanTokenType.RIGHT_PAR){
                    break;
                } else {
                    interpreter.error("SyntaxError", "Expected , or ) after the parameter " + parameterName + " in " + name + "(), got " + describe(after),
                            after.type == PrebuiltTusanTokenType.IDENTIFIER ? List.of("Separate parameters with a comma: " + parameterName + ", " + after.value) : null);
                }
            }
        }
        interpreter.tokenManager.nextToken(); // the )
        if (interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.COLON){
            interpreter.error("SyntaxError", "Expected : after the parameters of " + name + "(), got " + describe(interpreter.tokenManager.getNextToken()), List.of("function " + name + "(...):"));
        }
        interpreter.tokenManager.nextToken();

        List<Token> tokens = new ArrayList<>();
        int structures = 0;

        Token nextToken = interpreter.tokenManager.getNextToken();
        if (nextToken == null){
            interpreter.error("SyntaxError", "Unexpected end of file in function definition", Arrays.asList("Make sure your function has an 'end' token"));
            return this;
        }

        if (nextToken.type == PrebuiltTusanTokenType.ENDSTRUCTURE){
            interpreter.tokenManager.nextToken();
            tokens.add(new Token(PrebuiltTusanTokenType.ENDSCRIPT, "", interpreter));
        } else {
            while (true){
                nextToken = interpreter.tokenManager.nextToken();
                if (nextToken == null){
                    interpreter.error("SyntaxError", "Unexpected end of file in function definition", Arrays.asList("Make sure your function has an 'end' token"));
                    return this;
                }


                // if/while/loop/function have their own token types, only their group says STRUCTURE
                if (nextToken.group == PrebuiltTusanTokenGroup.STRUCTURE){
                    structures++;
                    tokens.add(nextToken);
                } else if (nextToken.type == PrebuiltTusanTokenType.ENDSTRUCTURE){
                    if (structures == 0){
                        break;
                    } else {
                        tokens.add(nextToken);
                        structures--;
                    }
                } else {
                    tokens.add(nextToken);
                }
            }
        }
        tokens.add(new Token(PrebuiltTusanTokenType.ENDSCRIPT, "function", interpreter));
        TokenManager e = new TokenManager(functionInterpreter);
        e.setTokens(tokens);
        functionInterpreter.setup(interpreter.data, e, null, null, interpreter.getCompileEnvironment());
        interpreter.data.funcs.put(name, new FunctionRegistry(parameters, functionInterpreter));

        return this;
    }

    private static String describe(Token token){
        if (token == null || token.type == PrebuiltTusanTokenType.ENDSCRIPT) return "the end of the script";
        return token.value.isEmpty() ? token.type.name() : token.value;
    }
}
