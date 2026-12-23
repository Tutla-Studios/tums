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
import net.tutla.tums.tusan.lexer.TokenType;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.base.Words;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/// Makes an item, a block or an entity that you can customize with `change`, and then `give`, `place` or `spawn` as often as you like. [Making your own things](https://wiki.tutla.net/tums/scripting/create) explains it step by step.
///
/// - It has the properties of an [item](https://wiki.tutla.net/tums/scripting/types/item), a [block](https://wiki.tutla.net/tums/scripting/types/block) or an [entity](https://wiki.tutla.net/tums/scripting/types/entity). The ones you have not changed are `nothing`, apart from its `type`
/// - A value that does not fit, like a level that is too high, is only an error once you give, place or spawn it
/// - Create it outside of events and every event can use it. They all share the same one, so a change made in one event is there in the others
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
/// With `custom` it is a new item, block or entity that the game did not have, called `tums:` and the name you give it. *Fabric and NeoForge.*
///
/// - The name is text in quotes, with only `a-z`, `0-9` and `_`. The game reads it from your scripts when it starts, so restart after adding one
/// - It starts out like the thing it is made `from`, which has to be written out as a name like `ITEM_DIAMOND` or as text. An item and a block can leave it out, and are made from paper and stone then. An entity cannot
/// - [Making your own things](https://wiki.tutla.net/tums/scripting/create#custom-things) tells what is copied
/// - `texture` gives it a picture of your own, a `.png` file, and `model` a shape of your own, a `.json` file from a program like Blockbench. Use either or both. The path is text in quotes, from the scripts folder or a full one. [Its looks](https://wiki.tutla.net/tums/scripting/create#how-it-looks) has all about them
///
/// ```lua
/// create custom item "ruby_sword" from ITEM_DIAMOND_SWORD as ruby_sword
/// change ruby_sword's ENCHANTMENT_FIRE_ASPECT to 2
///
/// create custom item "ruby" from ITEM_DIAMOND texture "images/ruby.png" as ruby
/// create custom block "ruby_lamp" from BLOCK_GLOWSTONE model "models/ruby_lamp.json" as ruby_lamp
/// ```
///
/// @tums.usage create item [type] as [name]
/// @tums.usage create block [type] as [name]
/// @tums.usage create entity [type] as [name]
/// @tums.usage create custom item [text] from [type] texture [file] model [file] as [name]
/// @tums.usage create custom block [text] from [type] texture [file] model [file] as [name]
/// @tums.usage create custom entity [text] from [type] texture [file] model [file] as [name]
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
        if (!custom && nextIsLook()) {
            interpreter.error("SyntaxError", "Only something made with create custom can have a texture or a model",
                    List.of("Like create custom item \"ruby\" texture \"ruby.png\" as ruby"));
        }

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

    private boolean nextIsLook() {
        TokenType next = interpreter.tokenManager.getNextToken().type;
        return next == TumsTokenType.TEXTURE || next == TumsTokenType.MODEL;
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
        Set<TokenType> looks = new HashSet<>();
        while (nextIsLook()) {
            Token word = interpreter.tokenManager.nextToken();
            if (!looks.add(word.type)) interpreter.error("SyntaxError", "There can only be one " + word.value, null);
            if (interpreter.tokenManager.nextToken().type != PrebuiltTusanTokenType.STRING) {
                interpreter.error("SyntaxError", word.value + " needs the path of a file in quotes",
                        List.of("Like " + word.value + (word.type == TumsTokenType.MODEL ? " \"models/ruby.json\"" : " \"images/ruby.png\"")));
            }
        }
        CustomContent content = Tums.getCustomContent();
        String problem = content == null ? "create custom only works on Fabric and NeoForge" : content.problem(kind, name);
        if (problem != null) interpreter.error("CustomContentError", problem, null);
        return CustomContent.NAMESPACE + ":" + name;
    }
}
