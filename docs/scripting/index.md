---
title: "Getting started"
summary: "Your first script, where it goes, and how to see what it does"
created: "2026-05-23"
updated: "2026-12-23"
isdoc: true
---

## Where scripts go

A script is a text file in the scripts folder, which Tums makes the first time it runs:

| Loader | Folder |
| --- | --- |
| Fabric and NeoForge | `tums/scripts/` in your Minecraft folder, or in the server's folder |
| Spigot/Paper | `plugins/Tums/scripts/` in the server's folder |

Name it something that ends with `.tsn`. Tums runs **every** file that is right in the folder, whatever its name, so keep notes and backups somewhere else. Files in folders inside of it are left alone.

## Your first script

Make a file called `hello.tsn`:

```lua
print "Tums is running"

on player_join
    send "Welcome, " + event_player to event_player
end
```

Start the game and open a singleplayer world, or start your server and join it. `print` writes to the console, and `send` puts the welcome in your chat.

The first line runs once, when the script loads. The part from `on` to `end` runs every time a player joins.

Scripts are only read when the game or the server starts, so **restart it after changing one**. There is no command to load them again.

## Seeing what it does

Everything Tums prints is in the console: the one of your server, or the game's log, which your launcher can show and which is in `logs/latest.log`. Every script and every event starts with a line that says `OUTPUT`.

If something is wrong an [error](/tums/reference/errors) is there too, with arrows under the place it went wrong.

## How a script is written

- Each line does one thing. Where a line ends does not matter to Tums, and neither do the spaces in front, so use them to keep it readable
- Structures like `on`, `if` and `loop` go on until their `end`
- Capitals matter: `print` is an effect and `Print` is not. Only the names of events can be written in capitals too

## Comments

Everything from a `#` to the end of the line is a comment, and Tums skips it. A `#` inside a string is just text.

```lua
# this whole line is a comment
print "hello"   # this part is a comment too
print "a # in a string stays"
```

## More than one script

Every script has its own variables and functions, and cannot see those of another. They run one after another when the game starts, in no fixed order, so do not count on one being first. Events only start once all of them are done.

## Where to go next

| I want to... | Go to |
| --- | --- |
| Know what a value can be, and do maths with it | [Expressions](/tums/scripting/basic/expressions) |
| Remember something | [Variables](/tums/scripting/basic/variable) |
| Make something happen | [Effects](/tums/scripting/basic/effects) |
| React to something in the game | [Events](/tums/scripting/events) |
| Make my own command | [Commands](/tums/scripting/commands) |
| Only do something sometimes | [If statements](/tums/scripting/basic/if) |
| Do something more than once | [Loops](/tums/scripting/basic/loops) and [functions](/tums/scripting/basic/functions) |
| Change a player, a mob, an item or a block | [Player](/tums/scripting/types/player), [entity](/tums/scripting/types/entity), [item](/tums/scripting/types/item) and [block](/tums/scripting/types/block) |
| Make a special sword, or a new item | [Making your own things](/tums/scripting/create) |
| Look something up | [Reference](/tums/reference) |
