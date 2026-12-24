package net.tutla.tums.tusan.nodes.base.function;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.base.Words;
import net.tutla.tums.tusan.nodes.expression.Expression;

import java.util.ArrayList;
import java.util.List;

/** Reads what is between the brackets of a function or a command: {@code (a, b: NUMBER, c = 1)} */
public final class Parameters {
    private Parameters() {}

    /** What is different for a function and a command */
    public interface Reader<P extends FunctionParameter> {
        P make(String name);

        /** Reads the type. The current token is the first one of it, and the last one of it afterwards */
        void type(P parameter);

        /** Stops the script if the default does not go with the type */
        void checkFallback(P parameter);
    }

    /**
     * The current token is the ( and afterwards the )
     *
     * @param of what has the parameters, like add()
     */
    public static <P extends FunctionParameter> List<P> read(TusanContext ctx, String of, Reader<P> reader) {
        Interpreter interpreter = ctx.interpreter;
        List<P> parameters = new ArrayList<>();
        boolean optionalSeen = false;
        if (interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.RIGHT_PAR) {
            while (true) {
                Token nameToken = interpreter.tokenManager.nextToken();
                Words.checkName(interpreter, nameToken, "the name of a parameter");
                if (nameToken.type != PrebuiltTusanTokenType.IDENTIFIER) {
                    interpreter.error("SyntaxError", "Expected a parameter name in " + of + ", got " + describe(nameToken), null);
                }
                String name = nameToken.value;
                if (parameters.stream().anyMatch(p -> p.name.equals(name))) {
                    interpreter.error("SyntaxError", of + " has two parameters called " + name, null);
                }
                P parameter = reader.make(name);

                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.COLON) {
                    interpreter.tokenManager.nextToken();
                    interpreter.tokenManager.nextToken();
                    reader.type(parameter);
                }

                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.EQUAL) {
                    optionalSeen = true;
                    interpreter.tokenManager.nextToken();
                    interpreter.tokenManager.nextToken();
                    parameter.setFallback(new Expression(ctx).create().value);
                    if (parameter.fallback != null) reader.checkFallback(parameter); // nothing is fine for any type: it was left out
                } else if (optionalSeen) {
                    interpreter.error("SyntaxError", "You cannot use required parameters after optional parameters", List.of("Move the optional parameters to the end"));
                }
                parameters.add(parameter);

                Token after = interpreter.tokenManager.getNextToken();
                if (after.type == PrebuiltTusanTokenType.COMMA) {
                    interpreter.tokenManager.nextToken();
                    if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.RIGHT_PAR) {
                        interpreter.error("SyntaxError", "Expected another parameter after the last , in " + of, List.of("Remove the , before the )"));
                    }
                } else if (after.type == PrebuiltTusanTokenType.RIGHT_PAR) {
                    break;
                } else {
                    interpreter.error("SyntaxError", "Expected , or ) after the parameter " + name + " in " + of + ", got " + describe(after),
                            after.type == PrebuiltTusanTokenType.IDENTIFIER ? List.of("Separate parameters with a comma: " + name + ", " + after.value) : null);
                }
            }
        }
        interpreter.tokenManager.nextToken(); // the )
        return parameters;
    }

    public static String describe(Token token) {
        if (token == null || token.type == PrebuiltTusanTokenType.ENDSCRIPT) return "the end of the script";
        return token.value.isEmpty() ? token.type.name() : token.value;
    }
}
