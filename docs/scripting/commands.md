---
title: "Commands"
summary: "Making your own commands, with arguments and tab completion"
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

With `command` you add a command to the game. It works like an [event](/tums/scripting/events): the lines run every time someone uses it.

```lua
command "hello"
    send "Hello " + event_player's name to event_player
end
```

`event_player` is who used it. From the console of a server there is no player, and `event_player` is `nothing`.

The name goes in quotes, without the `/`. Its words can only have `a-z`, `0-9`, `_` and `-` in them.

## For the server or for yourself

| | `command` | `client_command` |
| --- | --- | --- |
| Works | On your server, and in your own singleplayer world | In your own game, on any server you join |
| Who can use it | Everyone who plays there | Only you |
| Runs | On the server, so [effects](/tums/scripting/basic/effects#client-and-server) like `send` work | On the client, so effects like `show` work |
| Loaders | Fabric, NeoForge and Spigot/Paper | Fabric and NeoForge |

```lua
client_command "whereami"
    show "You are in " + event_player's world
end
```

If a server has a command of its own by the same name as your `client_command`, the one of the server runs.

## Arguments

What can be typed after the name goes in brackets, written like the parameters of a [function](/tums/scripting/basic/functions). Each one becomes a variable:

```lua
command "kit" (name: ["pvp", "archer"], who: PLAYER, amount: NUMBER = 1)
    give ITEM_ARROW, amount to who
    send "You got the " + name + " kit" to who
end
```

This is used like `/kit archer Ann 5`. An argument with a `=` can be left out, and is that value then. These go last.

| Type | What can be typed | What you get |
| --- | --- | --- |
| `STRING` | One word, or more of them in `"quotes"`. An argument without a type is this, or a `NUMBER` or `BOOL` if its default is one | Text |
| `NUMBER` | A number, like `5` or `-2.5` | A number |
| `BOOL` | `true` or `false` | `true` or `false` |
| `["one", "two"]` | One of the values in the list | That value |
| the name of a variable | One of the values in the list that it has | That value |
| `TEXT` | Everything up to the end of the line. Can only be the last argument | Text |
| `PLAYER` | The name of a player who is online | A [player](/tums/scripting/types/player) |
| `ITEM` `BLOCK` `ENTITY` `EFFECT` `ENCHANTMENT` `GAMEMODE` `WORLD` | One that is in the game, like `diamond` or `minecraft:diamond` | What its [name](/tums/reference/names) gives, like `ITEM_DIAMOND` |

Whoever types something that does not fit sees in red what is wrong and how the command is used, and the lines do not run.

## Tab completion

Tab works without doing anything for it. It shows what fits the argument: the values of a list, the players who are online, or everything of that kind in the game. Where anything can be typed it shows the name of the argument, like `<amount>`. A value with a space in it is put in quotes.

## Choices that change

Point an argument to a variable with a list, and it always has what is in the list at that moment. Tab shows a change right away:

```lua
set homes to ["base", "farm"]

command "home" (name: homes)
    send "Going to " + name to event_player
end

command "home add" (name: STRING)
    set homes to homes + name
end

command "home remove" (name: homes)
    set homes to homes - name
end
```

`homes + name` is the list with one more at its end, and `homes - name` is the list without it.

A list that a command points to is shared by the whole script. When a command, an event or a function changes it, all of them see that. Every other variable is [copied](/tums/scripting/events#variables-in-events), so a change to it is gone when the command ends.

There is one list for everyone, not one for each player. It starts over when the game or the server restarts.

The variable needs to have its list before the `command` line.

## Commands of more than one word

Put more words in the name. Commands can start with the same word, and Tab shows the next ones:

```lua
command "arena create" (name)
    send "Made " + name to event_player
end

command "arena delete" (name)
    send "Deleted " + name to event_player
end
```

## Who can use it

Without anything, everyone can. Put a `permission` after the brackets to change that:

```lua
command "boss" (amount = 1) permission "myserver.boss"
    create entity ENTITY_ZOMBIE as boss
    loop amount times
        spawn boss at 0, 70, 0
    end
end
```

- On Spigot/Paper, players need that permission. Operators have it, and permission plugins can give it to others
- On Fabric and NeoForge, only operators can use it. In a singleplayer world that is you, if cheats are on

Others do not see the command, and Tab does not show it to them. A `client_command` has no permission.

## Good to know

- A name that the game, a mod, a plugin or another script already has is a `CommandError`. A command of the game is never replaced
- A command goes in the script itself, not in a function, an event or another command
- It is there as soon as the script gets to it. One below a `wait` is there after that
- Like events, every use runs on its own. A `wait` in one does not hold up anything else
- Making a command this way is not the same as the [`player_command`](/tums/reference/events#player_command) event, which hears about every command a player runs
