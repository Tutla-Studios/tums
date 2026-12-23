package net.tutla.tums.tusan.nodes.expression;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;


/// An expression is anything that gives a value: `5`, `"hello"`, `lives - 1`, `event_player's health < 5`. Every place in the docs written like `[value]`, `[text]` or `[number]` takes one.
///
/// ## Values
///
/// | Kind | Written | |
/// | --- | --- | --- |
/// | Number | `5`, `2.5` | Decimals or not, they are the same kind: `1 == 1.0`. It always prints with a decimal: `5.0` |
/// | Text | `"hello"` or `'hello'` | `\"`, `\'`, `\\`, `\n` for a new line and `\t` for a tab work in it |
/// | True or false | `true`, `false` | What a comparison gives, and what `if` and `while` need |
/// | Nothing | `nothing` | No value at all. Prints as `null` |
/// | List | `["bats", "balls", "wickets"]` | Any values, in order |
/// | TSON | `{name: "Bob", age: 5}` | Values with a name each. A name is a word or text in quotes: `{"minecraft:speed": 2}` |
///
/// ### Time
///
/// A number with a unit after it is that time in seconds, so `5 minutes` is `300`. The units are `millisecond`, `second`, `minute`, `hour`, `day`, `week`, `month` (30 days) and `year` (365 days), with or without an `s` at the end.
///
/// ### Names in the game
///
/// <!-- include GameConstants -->
///
/// Read the [names reference](https://wiki.tutla.net/tums/reference/names) for every kind.
///
/// ## Text
///
/// `+` puts text together. A player, an entity, an item and a block can be added to text too, as they would print: `"Hello " + event_player`. A number cannot, so `"Lives: " + 5` is a `TypeError`.
///
/// `"ab" * 3` repeats text and gives `ababab`, up to 10000000 characters.
///
/// ## Items of a list
///
/// Write which one with an ordinal: `1st`, `2nd`, `3rd`, `4th` and so on. `item` is for a list or a TSON, where it counts the values in the order they were written. `character` is for text.
///
/// ```lua
/// print 3rd item in ["javascript", "python", "kungfu"]   # kungfu
/// print 2nd character in "hey"                           # e
/// print 1st item in {a: 7, b: 8}                         # 7.0
/// ```
///
/// One that is not there is an `OutOfBoundsException`. A TSON has no way to get a value by its name: use its place, or [loop](https://wiki.tutla.net/tums/scripting/basic/loops) over it.
///
/// ## Maths
///
/// `+`, `-`, `*`, `/`, `%` for the remainder, and `^` or `**` for a power. They follow the rules of maths:
///
/// - `*`, `/` and `%` come before `+` and `-`, and powers before those
/// - The same kind goes left to right, so `10 - 2 - 3` is `5`. Powers go right to left: `2 ^ 3 ^ 2` is `2 ^ 9`
/// - A minus in front is for the whole power, so `-2 ^ 2` is `-4`
/// - Dividing by 0 is a `ZeroDivisionError`, also with `%` or as `0 ^ -1`
///
/// Use brackets to group them any other way: `(1 + 2) * 3`.
///
/// ## Comparing
///
/// `==` or `is` for the same, `!=` for different, and `<`, `>`, `<=` and `>=` for numbers. They give `true` or `false`.
///
/// - Maths comes first, so `n + 1 == 3` compares `n + 1` with `3`
/// - Text has to match exactly, capitals too. Lists and TSON are the same when everything in them is
/// - Different kinds are never the same: `"5" == 5` is `false`
/// - An item, a block or an entity is the same as the name of its type: `event_item == ITEM_DIAMOND`
/// - A player or an entity is the same as itself, however you got it, and so is the block in one place. Two items are the same if their type, amount, name, lore, damage and enchantments are
///
/// `contains` and `in` look for a value in a list: `names contains "Bob"` and `"Bob" in names` ask the same. They do not work on text or a TSON.
///
/// ## Conditions
///
/// `and` needs both to be true, `or` needs one of them, and `not` turns it around. `&&` and `||` are other ways to write `and` and `or`.
///
/// `not` comes before `and`, and `and` before `or`, so `not a or b and c` means `(not a) or (b and c)`. `not` comes after a comparison: `not a == b` means `not (a == b)`.
///
/// Both sides are always worked out, so `x != nothing and x > 5` is still an error when `x` is `nothing`. Put one `if` inside the other for that.
///
/// The [operator reference](https://wiki.tutla.net/tums/reference/operators) has all of them in order.
///
/// @tums.title Expressions
/// @tums.summary Values, maths, comparisons and conditions in Tums
public class Expression extends Node {
    public Object value;

    public Expression(TusanContext ctx){
        super(ctx);
    }

    public Expression create(){
        // the loosest operator is or, so an expression is an Or, which reads everything above it:
        // Or > And > Not > Comparison > Sum > Term > Power > Factor
        value = new Or(ctx).create().value;
        return this;
    }
}
