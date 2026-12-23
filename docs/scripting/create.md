---
title: "Making your own things"
summary: "Customizing items, blocks and entities, and adding new ones to the game"
created: "2026-12-23"
updated: "2026-12-23"
isdoc: true
---

With `create` you make an item, a block or an entity, customize it, and use it as often as you like. It takes three steps:

1. `create` it
2. `change` what you want to be different
3. `give`, `place` or `spawn` it

## An item

```lua
create item ITEM_DIAMOND_SWORD as sword
change sword's name to "Excalibur"
change sword's lore to ["Pulled from a stone", "by a king"]
change sword's ENCHANTMENT_SHARPNESS to 5
change sword's unbreakable to true

on player_join
    give sword to event_player
end
```

`as sword` makes a variable called `sword`. It is an [item](/tums/scripting/types/item) like any other, with the same properties, but it is not in the game yet. Every `give` makes a new one that looks like it.

`give sword, 3 to event_player` gives three. Without a number it is as many as you changed its `amount` to, or one.

You can also give an entity one to hold or wear: `change event_entity's held_item to sword`.

## A block

```lua
create block BLOCK_OAK_FENCE_GATE as gate
change gate's state to {open: true, facing: "east"}

on server_start
    place gate at 0, 70, 0
    place gate at 5, 70, 0, WORLD_THE_NETHER
end
```

A [block](/tums/scripting/types/block) has its `type` and its `state` to change. Changing `state` again only changes the settings you name. Which there are depends on the block: the game shows them on the right of the F3 screen when you look at one.

`place` puts exactly one block there. Something of two blocks, like a door or a bed, needs a `place` for each half.

## An entity

```lua
create entity ENTITY_ZOMBIE as boss
change boss's nametag to "The Boss"
change boss's nametag_visible to true
change boss's max_health to 100
change boss's health to 100
change boss's scale to 2
change boss's held_item to ITEM_DIAMOND_AXE

on player_command
    if event_command == "boss" then
        spawn boss at event_player's x, event_player's y, event_player's z, event_player's world
    end
end
```

An [entity](/tums/scripting/types/entity) gets your changes in the order you made them. So change `max_health` before `health`, as its health cannot go over that.

## Good to know

- A property you did not change is `nothing` when you read it, as there is no real thing yet to look at. `type` is the exception
- Mistakes like a level that is too high only show up when it is given, placed or spawned
- Something created outside of events is there in every event, and they all share the same one. If you change it in an event, it stays changed for the next. To have a fresh one every time, `create` it inside of the event
- `create` and `change` do not need a server, so they can be at the top of a script. `give`, `place` and `spawn` do, so they belong in an event of the server

## Custom things

`create custom` adds something to the game that was not there before. *Fabric and NeoForge.*

```lua
create custom item "ruby_sword" from ITEM_DIAMOND_SWORD as ruby_sword
change ruby_sword's ENCHANTMENT_FIRE_ASPECT to 2

create custom block "ruby_block" from BLOCK_DIAMOND_BLOCK as ruby_block
create custom entity "ruby_zombie" from ENTITY_ZOMBIE as ruby_zombie
```

They are in the game as `tums:ruby_sword`, `tums:ruby_block` and `tums:ruby_zombie`, so commands have them too: `/give @s tums:ruby_sword`. After that line you use it like anything else you made with `create`.

What you `change` is for the ones you give, place or spawn from the script. One from a command is plain.

### The name

Text in quotes, with only `a-z`, `0-9` and `_`. In the game `ruby_sword` shows as Ruby Sword. An item and a block cannot have the same name, as a block has an item of its own.

Tums looks for these lines when the game starts, before any script runs. So the name and what it is made `from` have to be written out, not come from a variable, and you have to **restart the game after adding one**.

### What it is made from

It has to be something of Minecraft's own.

| | What it takes from it | What it does not | Without `from` |
| --- | --- | --- | --- |
| Item | What is a setting of the item: damage, durability, food, armor, how many fit in a stack | What makes it special, like shooting for a bow | Made from paper |
| Block | How hard and how slippery it is and which tools are good for it, its sound, its light | Its shape and what it does. It is always a plain full block, and drops itself with any tool | Made from stone |
| Entity | How it looks, moves and fights, its health and what it drops | What the game has in lists by name, like which mobs are undead and hurt by healing | Not possible |

An entity has to be made from something living, so not from an arrow or a boat. A player and a mannequin cannot be used either.

### How it looks

Without anything else it looks like what it is made from. A block looks like the other one does on its own, so one made from a fence is a single post. Some blocks have no model in the game, like a chest, a sign or water: one made from those needs a look of its own, or its line is a `CustomContentError`.

`texture` gives it a picture of your own and `model` a shape of your own:

```lua
create custom item "ruby" from ITEM_DIAMOND texture "images/ruby.png" as ruby
create custom block "ruby_lamp" from BLOCK_GLOWSTONE model "models/ruby_lamp.json" as ruby_lamp
create custom entity "ruby_ghost" from ENTITY_ZOMBIE texture "images/ruby_ghost.png" as ruby_ghost
```

They go after `from`, or after the name if there is no `from`. You can use one of them or both.

The path is text in quotes, and goes from the scripts folder. So `"images/ruby.png"` is `tums/scripts/images/ruby.png`. A full path works too, like `"/home/steve/ruby.png"` or `"C:/Users/Steve/ruby.png"`. Always write `/` between the folders, also on Windows. Like the name, it has to be written out.

If the file is not there or cannot be used, that line is a `CustomContentError` which says why. The game still has the item, block or entity, so nothing goes missing from your world. **Restart the game** after changing a file.

#### Textures

A texture is a `.png` picture.

| | What the picture is |
| --- | --- |
| Item | The item itself, usually 16 by 16 pixels |
| Block | Every side of the block, usually 16 by 16 pixels |
| Entity | The skin of the entity it is made from, so with every part in the same place as in the game's own picture. Its young, its armor and extra layers like a sheep's wool keep the game's look. One made from an ender dragon cannot have a texture |

For an item or a block that moves, put Minecraft's animation file next to the picture, called `ruby.png.mcmeta`.

An item or a block without `texture` and `model` also uses the picture with its name in the `tums/textures/` folder, next to `scripts`, if there is one: `tums/textures/ruby.png`.

#### Models

A model is a `.json` file, the kind resource packs use for items and blocks. In [Blockbench](https://www.blockbench.net) make a *Java Block/Item* and use *Export Block/Item Model*. A `.bbmodel` file does not work.

- Its pictures belong next to it. If the model uses the picture `ruby_lamp`, Tums looks for `ruby_lamp.png` in the same folder. The game's own, like `block/stone`, work as well
- With `texture` too, that picture is used for all of the model
- A block with a model still fills a whole block when you walk into it
- An entity can have one as well. It stands on the bottom of the model with the north side in front, and turns and grows with the entity, but its parts do not move and it does not show what it holds or wears. How big it is to hit comes from what it is made from

The files Tums makes for the game from all this are in `tums/generated/`. It writes them again every time, so do not change anything there.

### On a server

Everyone who joins a server with custom things needs Tums, with the same `create custom` lines in their own scripts. The server does not send the pictures and models either, so they need those files too.

If several scripts create the same custom thing, the first script by name decides what it is made from and how it looks.
