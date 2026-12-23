package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.Tums;
import net.tutla.tums.platform.CustomContent;
import net.tutla.tums.platform.GameNames;
import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.Properties;
import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tums.TumsTokenType;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.base.Words;

import java.util.List;
import java.util.Map;

/// ### create
/// ```create item|block|entity [type] as [variable name]```
///
/// - Makes an item, a block or an entity you can customize with `change`, and then `give`, `place` or `spawn` as often as you like
/// - It has the properties of an [item](https://wiki.tutla.net/tums/scripting/types/item), a [block](https://wiki.tutla.net/tums/scripting/types/block) or an [entity](https://wiki.tutla.net/tums/scripting/types/entity). The ones you have not changed are `nothing` until it is in the game
/// - A value that does not fit, like a level that is too high, is an error once you give, place or spawn it
/// - Create it outside of events and every event can use it. They all share it, so a change in one is there in the others
///
/// ```lua
/// create item ITEM_DIAMOND_SWORD as sword
/// change sword's name to "Excalibur"
/// change sword's ENCHANTMENT_SHARPNESS to 5
///
/// on player_join
///     give sword to event_player
/// end
/// ```
///
/// ### create custom
/// ```create custom item|block|entity [name] from [type] as [variable name]```
///
/// Adds a new item, block or entity to the game itself, called `tums:[name]`, so commands like `/give` have it too. *Fabric and NeoForge.*
///
/// - It starts out like the thing it is made `from`, and you can `change` it like above. That is for the ones you give, place or spawn, while one from a command stays plain
/// - An item gets everything that is a setting of the other: damage, durability, food, armor. Not what is special about it, like shooting for a bow
/// - A block is always a plain full block, as hard as the other, that drops itself. An entity is always a living one, and looks and acts like the other
/// - `from` can be left out for an item and a block. It has to be something of Minecraft's own
/// - The name has to be text in quotes, with only `a-z`, `0-9` and `_`. The game reads it when it starts, so restart after adding one
/// - To give an item or a block a look of its own, put a picture called `[name].png` in the `tums/textures/` folder, next to `scripts`
/// - On a modded server everyone who joins needs Tums with the same `create custom` lines
///
/// ```lua
/// create custom item "ruby_sword" from ITEM_DIAMOND_SWORD as ruby_sword
/// change ruby_sword's ENCHANTMENT_FIRE_ASPECT to 2
/// ```
public class Create extends PlatformEffect {
    public Create(TusanContext ctx) {
        super(ctx);
    }

    public Create create() {
        boolean custom = interpreter.currentToken.type == TumsTokenType.CUSTOM;
        if (custom) interpreter.tokenManager.nextToken();
        Blueprint.Kind kind = CustomContent.kind(interpreter.currentToken);
        if (kind == null) {
            interpreter.error("SyntaxError", "create needs item, block or entity, not " + interpreter.currentToken.value,
                    List.of("Like create item ITEM_DIAMOND_SWORD as sword"));
        }
        interpreter.tokenManager.nextToken();
        String id = custom ? customId(kind) : id(kind);

        interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.KEYWORD, "as");
        Token name = interpreter.tokenManager.nextToken();
        Words.checkName(interpreter, name, "the name of a variable");
        if (name.type != PrebuiltTusanTokenType.IDENTIFIER) interpreter.error("SyntaxError", "Expected the name of a variable after as", null);

        Map<String, Variable> scope = interpreter.data.scopeOf(name.value); // as with set
        (scope != null ? scope : interpreter.data.vars).put(name.value, new Blueprint(name.value, kind, id));
        return this;
    }

    private String id(Blueprint.Kind kind) {
        Object type = value();
        if (!(type instanceof String) && !(type instanceof TumsObject)) {
            interpreter.error("TypeError", "create needs the name of " + kind.text, null);
        }
        String id = Properties.id("type", type instanceof TumsObject object ? object.properties.get("type").value : type);
        GameNames names = Tums.getGameNames();
        if (names != null && !names.exists(kind.names, id)) interpreter.error("UndefinedName", id + " is not " + kind.text + " in the game", null);
        return id;
    }

    // Everything here has to be written out, as CustomContent finds it without running the script
    private String customId(Blueprint.Kind kind) {
        Token text = interpreter.currentToken;
        String name = Utils.unquote(text.value);
        if (text.type != PrebuiltTusanTokenType.STRING || !CustomContent.isName(name)) {
            interpreter.error("SyntaxError", "create custom needs a name in quotes, with only a-z, 0-9 and _",
                    List.of("Like create custom item \"ruby\" from ITEM_DIAMOND as ruby"));
        }
        if (interpreter.tokenManager.getNextToken().type == TumsTokenType.FROM) {
            expect(TumsTokenType.FROM);
            if (CustomContent.base(interpreter.currentToken) == null) {
                interpreter.error("SyntaxError", "from needs a name like " + kind.names + "_... or text in quotes", null);
            }
        }
        CustomContent content = Tums.getCustomContent();
        String problem = content == null ? "create custom only works on Fabric and NeoForge" : content.problem(kind, name);
        if (problem != null) interpreter.error("CustomContentError", problem, null);
        return CustomContent.NAMESPACE + ":" + name;
    }
}
