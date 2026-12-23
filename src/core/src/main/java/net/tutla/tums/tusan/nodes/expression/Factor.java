package net.tutla.tums.tusan.nodes.expression;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tums.GameConstants;
import net.tutla.tums.tusan.Types;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.base.Effect;
import net.tutla.tums.tusan.nodes.base.Name;
import net.tutla.tums.tusan.nodes.base.Words;
import net.tutla.tums.tusan.nodes.base.function.ExecuteFunction;

import java.util.*;

/// ## Factor
///
/// This is the atom of TuSK. A Factor takes in a `NUMBER`, `STRING`, `BOOL`, `TYPE`, `KEYWORD` or `IDENTIFIER`. A Factor could be:
///
/// - A Number
/// - A String
/// - A Boolean (true/false)
/// - A Type (any of the above)
/// - `( [expression] )` (So we can use brackets and combine [expression]s, this lets put [expression]s inside [expression]s aswell)
/// - A Function (aka `IDENTIFIER`)
/// - A Variable (aka `IDENTIFIER`)
///   - Could be just a variable
///   - Could be a property
///   - Could be an item of a list/string, to access an item of a list/string you can `[ordinal number] item in [expression]` where ordinal number is 1st 2nd 3rd 4th 5th... and expression is a list/string
///     - Example `3rd item in ["javascript", "python", "kungfu"]` returns `"kungfu"`
///     - Example `2nd character in "hey"` returns `"e"`
/// - A List
///   - Expressions seperated by commas inside square brackets make a list
///   - For example: `["bats", "balls", "wickets"]` makes a list
/// - A name of something in the game, read below
/// - A function (effects/functions that return variables, you could make your own or read the [effects list](https://wiki.tutla.net/tums/scripting/basic/effects)
///
/// ### Names in the game
///
/// <!-- include GameConstants -->
public class Factor extends Node {
    public Object value;
    private final Utils util = new Utils();
    public Factor(TusanContext ctx){
        super(ctx);
    }

    public Factor create(){
        value = token.value;
        if (token.type == PrebuiltTusanTokenType.OPERATOR && "-".equals(token.value)) {
            interpreter.tokenManager.nextToken();
            Object operand = new Power(ctx).create().value; // -2 ^ 2 is -(2 ^ 2), as in maths
            if (!(operand instanceof Number)){
                interpreter.error("TypeError", "Expected a number after '-'", null);
                return this;
            }
            value = -((Number) operand).doubleValue();
            return this;
        } else if (token.type == PrebuiltTusanTokenType.NUMBER){
            this.value = Double.parseDouble(token.value);
            if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.TIME){
                HashMap<String, Double> timeUnits = new HashMap<>();
                timeUnits.put("millisecond", 0.001);
                timeUnits.put("second", 1.0);
                timeUnits.put("minute", 60.0);
                timeUnits.put("hour", 3600.0);
                timeUnits.put("day", 86400.0);
                timeUnits.put("week", 604800.0);
                timeUnits.put("month", 2592000.0);
                timeUnits.put("year", 31536000.0);

                value = (Double) value*timeUnits.get(interpreter.tokenManager.nextToken().value);
            }
        } else if (token.type == PrebuiltTusanTokenType.STRING){
            value = Utils.unquote(token.value); // the token keeps its quotes, the value does not
        } else if (token.type == PrebuiltTusanTokenType.BOOL){
            value = Objects.equals(token.value, "true");
        } else if (token.type == PrebuiltTusanTokenType.NOTHING) {
            value = null;
        } else if (token.type == PrebuiltTusanTokenType.CONSTANT) {
            value = constant(token);
        } else if (token.type == PrebuiltTusanTokenType.TYPE){
            switch (token.value) {
                case "NUMBER" -> value = Types.NUMBER;
                case "STRING" -> value = Types.STRING;
                case "NOTHING" -> value = Types.NOTHING;
                case "BOOLEAN" -> value = Types.BOOL;
            }
        } else if (token.type == PrebuiltTusanTokenType.EFFECT) {
            value = new Effect(ctx).create().value;
        } else if (token.type == PrebuiltTusanTokenType.IDENTIFIER){
            Object ordn = util.isOrdinal(token);
            if (ordn != null){
                int n = ((Double) ordn).intValue();
                n--;
                interpreter.tokenManager.expectTokenClassic("KEYWORD:character|KEYWORD:item");
                interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.LOGIC, "in");
                interpreter.tokenManager.nextToken();
                Object list = new Factor(ctx).create().value;
                int size = list instanceof List<?> l ? l.size() : list instanceof Map<?, ?> m ? m.size() : list instanceof String s ? s.length() : -1;
                if (size < 0){
                    interpreter.error("TypeError", "You can only take an item of a list, a TSON or a string", null);
                    value = null;
                } else if (n < 0 || n >= size){
                    interpreter.error("OutOfBoundsException", "There is no " + token.value + " item, it only has " + size, null);
                    value = null;
                } else if (list instanceof List<?> l) {
                    value = l.get(n);
                } else if (list instanceof Map<?, ?> m) {
                    value = new ArrayList<>(m.values()).get(n);
                } else {
                    value = String.valueOf(((String) list).charAt(n));
                }
            } else if (interpreter.data.hasVar(token.value)){
                value = new Name(ctx).create().value;
            } else if (interpreter.data.funcs.containsKey(token.value)){
                value = new ExecuteFunction(ctx).create().value;
            } else {
                interpreter.error("UndefinedVariable",token.value+" was not defined", null);
            }
        } else if (token.type == PrebuiltTusanTokenType.LEFT_PAR) {
            interpreter.tokenManager.nextToken();
            value = new Expression(ctx).create().value;
            interpreter.tokenManager.expectTokenType(PrebuiltTusanTokenType.RIGHT_PAR);
        } else if (token.type == PrebuiltTusanTokenType.LEFT_CURLY){ // TSON :fire: (Tutla's Object Notation or Tutla's Shitty Object Notation)
            LinkedHashMap<String, Object> dict = new LinkedHashMap<>();
            while (interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.RIGHT_CURLY){
                Token e = interpreter.tokenManager.nextToken();
                if (e.type == PrebuiltTusanTokenType.STRING || e.type == PrebuiltTusanTokenType.IDENTIFIER || e.type == PrebuiltTusanTokenType.CONSTANT || isKey(e)){
                    String key = e.type == PrebuiltTusanTokenType.STRING ? Utils.unquote(e.value)
                            : e.type == PrebuiltTusanTokenType.CONSTANT ? constant(e) : e.value;
                    interpreter.tokenManager.expectTokenType(PrebuiltTusanTokenType.COLON);
                    interpreter.tokenManager.nextToken();
                    Object val = new Expression(ctx).create().value;
                    dict.put(key, val);
                } else {
                    interpreter.error("InvalidTSON", "TSON Key must either be a string or non-keyword (identifier) token", null);
                }
                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.COMMA){
                    interpreter.tokenManager.nextToken();
                }
                // TODO: check if no ending RIGHT_CURLY
            }
            interpreter.tokenManager.expectTokenType(PrebuiltTusanTokenType.RIGHT_CURLY);
            value = dict;
        } else if (token.type == PrebuiltTusanTokenType.LEFT_SQUARE){
            List<Object> list = new ArrayList<>();
            while (interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.RIGHT_SQUARE){
                interpreter.tokenManager.nextToken();
                list.add(new Expression(ctx).create().value);
                if (interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.COMMA && interpreter.tokenManager.getNextToken().type != PrebuiltTusanTokenType.RIGHT_SQUARE){
                    interpreter.error("InvalidList", "Invalid list, seperate items using a comma and close it in a square bracket", null);
                }
                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.COMMA){
                    interpreter.tokenManager.nextToken();
                }
            }
            interpreter.tokenManager.expectTokenType(PrebuiltTusanTokenType.RIGHT_SQUARE);
            value = list;
            // TODO: check if no ending RIGHT_SQUARE
        } else {
            Words.checkName(interpreter, token, "used as a variable");
            interpreter.error("InvalidFactor",value.toString()+" is not a valid factor",null);
        }

        if ((value instanceof String || value instanceof List || value instanceof Map) && interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.LEFT_SQUARE){
            // TODO should add indexing similar to native tusan
        }



        return this;
    }

    // an effect or a keyword can be a key, just like it can be a property: {damage: 5}
    private static boolean isKey(Token token){
        return token.group == PrebuiltTusanTokenGroup.EFFECT || token.group == PrebuiltTusanTokenGroup.KEYWORD || token.group == PrebuiltTusanTokenGroup.EVENT;
    }

    // the value of a name like ITEM_DIAMOND
    private String constant(Token name){
        String id = GameConstants.value(name.value);
        if (id == null) interpreter.error("UndefinedName", "The game has no " + name.value, null);
        return id;
    }
}
