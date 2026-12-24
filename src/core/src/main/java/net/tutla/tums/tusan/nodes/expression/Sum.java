package net.tutla.tums.tusan.nodes.expression;

import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/// @tums.operator + :: numbers, texts, or a list and anything :: The sum, or the texts put together. One of the texts can be a player, an entity, an item or a block. For a list, a new list with the value at its end, or with all values of a second list :: "a" + "b" :: ab
/// @tums.operator - :: numbers, or a list and anything :: The difference. For a list, a new list without that value, or without all values of a second list :: 5 - 3 :: 2.0
public class Sum extends Node {
    /// The result
    public Object value;

    /// Creates the node at the first token of its left side
    public Sum(TusanContext ctx){
        super(ctx);
    }

    /// Reads one or more `Term`s joined by `+` or `-`
    public Sum create(){
        value = new Term(ctx).create().value;
        while (true){
            Token op = interpreter.tokenManager.getNextToken();
            if (op.type != PrebuiltTusanTokenType.OPERATOR || !(op.value.equals("+") || op.value.equals("-"))) return this;
            interpreter.tokenManager.nextToken(); // the operator
            interpreter.tokenManager.nextToken(); // the first token of the right side
            Object right = new Term(ctx).create().value;
            if (op.value.equals("+")){
                // a player, entity, item or block joins text as it prints
                if (value instanceof TumsObject a && right instanceof String) value = a.toString();
                if (right instanceof TumsObject b && value instanceof String) right = b.toString();
                if (value instanceof List<?> list){
                    value = joined(list, right);
                } else if (value instanceof String a && right instanceof String b){
                    value = a + b;
                } else if (value instanceof Number a && right instanceof Number b){
                    value = a.doubleValue() + b.doubleValue();
                } else {
                    interpreter.error("TypeError", "Invalid types provided to add", List.of("You can only add string+string, number+number and list+anything"));
                }
            } else if (value instanceof List<?> list){
                value = without(list, right);
            } else if (value instanceof Number a && right instanceof Number b){
                value = a.doubleValue() - b.doubleValue();
            } else {
                interpreter.error("TypeError", "Invalid types provided to subtract", null);
            }
        }
    }

    private static List<Object> joined(List<?> list, Object added){
        List<Object> all = new ArrayList<>(list);
        if (added instanceof List<?> more) all.addAll(more); else all.add(added);
        return all;
    }

    private static List<Object> without(List<?> list, Object removed){
        List<?> all = removed instanceof List<?> more ? more : Collections.singletonList(removed);
        List<Object> left = new ArrayList<>(list);
        left.removeIf(value -> all.stream().anyMatch(one -> Comparison.same(value, one)));
        return left;
    }
}
