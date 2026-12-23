package net.tutla.tums.tusan.nodes.base;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.expression.Expression;

import java.util.List;

/// ```lua
/// set health to 5
///
/// if health > 15 then
///     print "Healthy"
/// elseif health > 5 then
///     print "Hurt"
/// else
///     print "Almost dead"
/// end
/// ```
///
/// - The [condition](https://wiki.tutla.net/tums/scripting/basic/expressions#conditions) after `if` has to be `true` or `false`. Anything else, like a number, is a `TypeError`
/// - If it is true, the lines up to the next `elseif`, `else` or `end` run, and the rest is skipped
/// - If not, each `elseif` is tried in order. There can be as many as you like, or none
/// - If none of them were true, the lines after `else` run. It can be left out
/// - `end` closes the whole thing, just once
///
/// @tums.title If Statements
/// @tums.summary Running lines only when something is true
/// @tums.structure if [condition] then\n    ...\nelseif [condition] then\n    ...\nelse\n    ...\nend
/// @tums.does Runs the lines after the first condition that is true, or the ones after `else`. `elseif` and `else` can be left out
public class If extends Node {
    public Expression condition;
    public Boolean end = false;
    public Boolean success = false;
    public Integer structures = 0;

    private Boolean runIf;
    private Boolean runElse;

    public If(TusanContext ctx){
        super(ctx);
    }

    public If create(){
        this.condition = new Expression(ctx).create();
        interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.KEYWORD, "then");

        if (!(condition.value instanceof Boolean runIf)){
            interpreter.error("TypeError", "Evaluated expression must return a boolean output", null);
            return this;
        }
        boolean runElse = false;
        boolean elseSeen = false;

        while (!end){
            // after a return or a break inside a branch, the rest of this if is only skipped over
            boolean stopped = interpreter.end || interpreter.breaking;
            Token nxt = interpreter.tokenManager.getNextToken();
            if (nxt.type == PrebuiltTusanTokenType.ENDSCRIPT){
                interpreter.error("SyntaxError", "This if has no end", List.of("Write end after its last line"));
            }
            if (structures == 0 && elseSeen && nxt.type == PrebuiltTusanTokenType.KEYWORD
                    && (nxt.value.equals("else") || nxt.value.equals("elseif"))){
                interpreter.tokenManager.nextToken();
                interpreter.error("SyntaxError", "There is already an else before this " + nxt.value,
                        List.of("An if can have only one else, and it goes last"));
            }
            if (nxt.type== PrebuiltTusanTokenType.ENDSTRUCTURE){
                if (structures == 0){
                    interpreter.tokenManager.nextToken();
                    end = true;
                    break;
                } else {
                    structures--;
                    interpreter.tokenManager.nextToken();
                }
            } else if ((nxt.type == PrebuiltTusanTokenType.KEYWORD && nxt.value.equals("elseif")) && structures == 0) {
                interpreter.tokenManager.nextToken();
                if (!runIf && !success && !stopped){ // once a branch was taken, later elseifs are skipped
                    interpreter.tokenManager.nextToken();
                    condition = new Expression(ctx).create();
                    if (!(condition.value instanceof Boolean)){
                        interpreter.error("TypeError", "Evaluated expression must return a boolean output", null);
                    }
                    if ((boolean) condition.value){
                        interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.KEYWORD, "then");
                        runIf = true;
                        runElse = false;
                        success = true;
                    } else {
                        runIf = false;
                        runElse = false;
                    }
                } else {
                    success = true;
                    runIf = false;
                    runElse = false;
                }
            } else if((nxt.type == PrebuiltTusanTokenType.KEYWORD && nxt.value.equals("else")) && structures == 0){
                elseSeen = true;
                interpreter.tokenManager.nextToken();
                if (!runIf && success == false){
                    runElse = true;
                } else {
                    runElse = false;
                    runIf = false;
                    success = true;
                }
            } else {
                Token e = interpreter.tokenManager.nextToken();

                if ((runIf || runElse) && !stopped){
                    new Statement(ctx).create();
                } else {
                    // if/while/loop/function have their own token types, only their group says STRUCTURE
                    if (nxt.group == PrebuiltTusanTokenGroup.STRUCTURE){
                        structures++;
                    }
                }
            }
        }


        return this;
    }
}
