package net.tutla.tums.tusan.nodes.base;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.node.NodeConfig;
import net.tutla.tums.tusan.nodes.effects.Print;
import net.tutla.tums.tusan.nodes.effects.Set;

/// An effect is a line that does something: `print "hi"`, `give ITEM_DIAMOND to event_player`. Each line of a script starts with one, or with a structure like `if`.
///
/// The tables below list them all. Click one for how to write it, what it does and an example.
///
/// ## Client and server
///
/// Minecraft has two sides. The *client* is the game on your screen, and the *server* is what runs the world. Your own singleplayer world has a server too, inside the game.
///
/// | Where the code is | Runs on |
/// | --- | --- |
/// | A script on Spigot/Paper or a modded server | The server |
/// | A script in your own game, outside of events | The client |
/// | An [event](https://wiki.tutla.net/tums/scripting/events) of the client, like `key_press` | The client |
/// | An event of the server, like `player_join`, also in singleplayer | The server |
///
/// Server effects work in your own game as well, as long as you are in a singleplayer world. While you play on someone else's server they are a `NoServer` error. Client effects only work in your own game, on Fabric and NeoForge. On a server they are a `NoClient` error.
///
/// Put effects for the game inside of an event. On Fabric and NeoForge scripts are loaded while the game or the server is still starting: no server runs yet and you are not in a world, so outside of an event they are an error. On Spigot/Paper scripts are loaded once the server runs, but before anyone is on it. `print`, `set`, `wait`, `create` and changing what you created work everywhere.
///
/// ## Effects for anything
///
/// <!-- table effects-anywhere -->
///
/// ## Effects for both sides
///
/// What these do, and how they are written, depends on the side they run on.
///
/// <!-- table effects-both -->
///
/// ## Server effects
///
/// These act on the players and the world of a server.
///
/// <!-- table effects-server -->
///
/// Where an effect takes a player, use a variable like `event_player`, or the name of someone who is online: `send "hi" to "Steve"`.
///
/// ## Client effects
///
/// These act on you, the player whose game the script runs in, on any server you join. *Fabric and NeoForge.*
///
/// <!-- table effects-client -->
///
/// ## Order and mistakes
///
/// An effect is done before the next line runs. A mistake in one, like a player who is not online, stops the script or that run of the event there, and prints an [error](https://wiki.tutla.net/tums/reference/errors) that says where and why.
///
/// The name of an effect cannot be the name of a variable or a function. The other way around, starting a line with a name that is not an effect is an `UnknownEffect` error.
///
/// Other mods and plugins can add effects. [CraftyTML](https://wiki.tutla.net/ctml/tutorial/tums) adds `ctml`, for menus and other interfaces, and [Developer](https://wiki.tutla.net/tums/developer) explains how to make one.
///
/// @tums.title Effects
/// @tums.summary Every effect, and the side it works on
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
