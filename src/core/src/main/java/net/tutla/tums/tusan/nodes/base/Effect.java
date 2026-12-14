package net.tutla.tums.tusan.nodes.base;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.node.NodeConfig;
import net.tutla.tums.tusan.nodes.effects.Print;
import net.tutla.tums.tusan.nodes.effects.Set;

/// Effects are what you want the language to do or effect. Here are some example effects to get started:
///
/// <!-- include Print -->
///
/// <!-- include Set -->
///
/// <!-- include Wait -->
///
/// ## Server effects
///
/// These act on the server: on Spigot/Paper, on a modded server, or in your own singleplayer world. They do not work while you are playing on someone else's server.
///
/// Where an effect takes a player or an entity, use a variable like `event_player`, or the name of an online player: `send "hi" to "Steve"`
///
/// <!-- include Change -->
///
/// <!-- include Send -->
///
/// <!-- include Broadcast -->
///
/// <!-- include Title -->
///
/// <!-- include Actionbar -->
///
/// <!-- include Teleport -->
///
/// <!-- include Give -->
///
/// <!-- include Heal -->
///
/// <!-- include Damage -->
///
/// <!-- include Kill -->
///
/// <!-- include Gamemode -->
///
/// <!-- include Kick -->
///
/// <!-- include RunCommand -->
///
/// ## Client effects
///
/// These act on you, the player whose game the script runs in, on any server you join. *Fabric and NeoForge.* They do not work in scripts on a server.
///
/// <!-- include Say -->
///
/// <!-- include Show -->
///
/// <!-- include Toast -->
///
/// <!-- include PlaySound -->
///
/// <!-- include Copy -->
///
/// <!-- include Look -->
///
/// <!-- include SelectSlot -->
///
/// <!-- include Swing -->
///
/// ## Reserved words
///
/// The name of an effect cannot be the name of a variable or a function, so `set title to "x"` followed by `print title` is an error. The same goes for `by`, the names of [events](https://wiki.tutla.net/tums/scripting/events), and [names in the game](https://wiki.tutla.net/tums/scripting/basic/expressions) like `ITEM_DIAMOND`. Longer names like `my_title` and properties like `box's title` are fine.
///
/// @tums.title Effects
/// @tums.summary How to use effects in tums
public class Effect extends Node {
    public Object value;
    public Effect(TusanContext ctx){
        super(ctx);
        NodeConfig conf = new NodeConfig();
        conf.addCategoryToken(PrebuiltTusanTokenType.PRINT, Print.class);
        conf.addCategoryToken(PrebuiltTusanTokenType.SET, Set.class);
        this.setNodeConfig(conf);
//        if (token.value.equals("print")){
//            interpreter.tokenManager.nextToken();
//            new Print(ctx).create();
//        } else if (token.value.equals("set")) {
//            new Set(ctx).create();
//        } else if (token.value.equals("wait")){
//            //new Wait(token).create();
//        }
    }
    public Effect create(){

        value = null;
        return this;
    }
}
