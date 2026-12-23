---
title: "Acting on the game"
summary: "Changing the game from a node, and firing events"
created: "2026-12-23"
updated: "2026-12-23"
isdoc: true
---

Every script, and every run of an event, is on a thread of its own. Minecraft may only be touched from its own thread, so a node has to hand its work over. Tums has what you need for that, on every loader.

## The two sides

```java
ServerActions server = Tums.getServerActions();   // null if no server runs here
ClientActions client = Tums.getClientActions();   // null on a server
```

They do what the effects of Tums do: `server.give(...)`, `server.title(...)`, `client.toast(...)`. All of them move to the game's thread, and return once it is done. The [ServerActions](/tums/reference/java/serveractions) and [ClientActions](/tums/reference/java/clientactions) pages list them.

`server.run(...)` does the same for code of your own. `client.run(...)` does it on the client.

Which side the script itself is on is in `interpreter.getCompileEnvironment()`.

## An example

This adds `launch event_player`:

```java
public class LaunchNode extends Node {
    public LaunchNode(TusanContext ctx) {
        super(ctx);
    }

    @Override
    public LaunchNode create() {
        Object value = new Expression(ctx).create().value;
        if (!(value instanceof TumsObject entity)) {
            interpreter.error("TypeError", "launch needs a player or an entity", null);
            return this;
        }
        ServerActions server = Tums.getServerActions();
        if (server == null) {
            interpreter.error("NoServer", "There is no server running here", null);
            return this;
        }
        try {
            server.run(() -> entity.change("velocity_y", 1.0));
        } catch (IllegalArgumentException | IllegalStateException e) {
            interpreter.error("EffectError", e.getMessage(), null);
        }
        return this;
    }
}
```

What you throw inside of `run` comes out of it:

- An `IllegalArgumentException` as it is. Use it for a mistake in the script, with a message for the person who wrote it
- Anything else as an `IllegalStateException`. That is also what you get when the game does not get to it in 10 seconds

## Players, entities, items and blocks

In a script these are a `TumsObject`. It has read its properties when it was made, so you can look at `properties` from any thread. `renew()` reads them again if they may have changed since, and is for a script's thread, as it waits for the game. A script that uses a property does that by itself. `change(property, value)` changes one in the game, and has to run on the server's thread.

The Minecraft object is the value of the `javaclass` property:

```java
Object minecraft = entity.properties.get("javaclass").value;
```

On a client that can be the client's copy, and for a player an old one from before they died. Look up the one the server has now, by its UUID, before you change it yourself.

To make one from a Minecraft object:

| | Fabric and NeoForge | Spigot/Paper |
| --- | --- | --- |
| Entity or player | `TumsCommon.objects().of(name, entity)` | `PaperEntity.of(name, entity)` |
| Block | `TumsCommon.objects().block(name, level, pos, state)` | `new PaperBlock(name, block)` |
| Item | `TumsCommon.objects().item(name, stack, slot)` | `new PaperItem(name, stack, slot)` |

The slot is where the item is, so that changing it changes it there. With `null` it can only be read. Make them on the game's thread, as that is when they read their properties.

## Firing events

`TumsAPI.executeEvent` runs every `on` in the scripts that waits for an event, with the variables you give it:

```java
HashMap<String, Variable> variables = new HashMap<>();
variables.put("event_player", PaperEntity.of("event_player", player));
variables.put("event_message", new Variable("event_message", "hello", null));
TumsAPI.executeEvent("PLAYER_CHAT", variables, MinecraftEnvironment.SERVER);
```

It returns straight away. Numbers have to be a `Double`.

!((warning Only the events of Tums)[Scripts can only listen to the events in the reference. TumsAPI.addEvent adds a name to the list, but the lexer does not know it yet, so on with that name is an error])
