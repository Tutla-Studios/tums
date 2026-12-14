package net.tutla.tums.tums;

/// !((warning This Page is still under development!)[Most documentation is incomplete or outdated])
///
/// To react to an event use the `on` structure with the desired event to detect.
///
/// ### Example
///
/// ```lua
/// on [event]
///     ...
/// end
/// ```
///
/// Example:
/// ```lua
/// on left_click
///     print "you clicked!"
/// end
/// ```
///
/// This will print "you clicked!" every time you left click.
///
/// ### Event Variables
///
/// Some events have variables associated with them. These can be accessed using `event_*`. For example in an `attack` event you can access the `event_entity` to get the entity or if it was a player you can access `event_player`.
///
/// Example:
/// ```lua
/// on attack
///     if event_player's health <= 5 then
///         print "You are low!"
///     else
///         print "You are not low!"
///     end
/// end
/// ```
///
/// This will print "You are low!" if the player's health is less than or equal to 2.5 hearts
///
/// ### Event Types
///
/// Events marked *Fabric and NeoForge* are about your own mouse and keyboard. The ones from `server_start` on happen on the server, so they work on Spigot/Paper, on a modded server and in your own singleplayer world, but not while you are playing on someone else's server.
///
/// Events are told to scripts after they happen, so a script cannot cancel one.
///
/// <!-- events -->
///
/// @tums.title Events
/// @tums.summary How to react to events in tums
public enum EventType {
    // client side
    /// When a key is pressed, in menus too. Held-down repeats don't count. *Fabric and NeoForge.*
    /// - `event_key` - The key, like `a`, `space` or `left.shift`
    KEY_PRESS,
    /// On every left click. Including menus, holding down the button, etc. On Spigot/Paper: when a player left clicks the air or a block.
    /// - `event_player` - *Spigot/Paper only:* the [player](https://wiki.tutla.net/tums/scripting/types/player) who clicked
    LEFT_CLICK,
    /// When left mouse button is released. Including menus and anywhere else within the window. *Fabric and NeoForge.*
    LEFT_RELEASE,
    /// On every right click. Including menus, holding down the button, etc. On Spigot/Paper: when a player right clicks the air or a block.
    /// - `event_player` - *Spigot/Paper only:* the [player](https://wiki.tutla.net/tums/scripting/types/player) who clicked
    RIGHT_CLICK,
    /// When right mouse button is released. Including menus and anywhere else within the window. *Fabric and NeoForge.*
    RIGHT_RELEASE,
    /// On every middle click. *Fabric and NeoForge.*
    MIDDLE_CLICK,
    /// When the middle mouse button is released. *Fabric and NeoForge.*
    MIDDLE_RELEASE,
    /// When scrolling up. *Fabric and NeoForge.*
    SCROLL_UP,
    /// When scrolling down. *Fabric and NeoForge.*
    SCROLL_DOWN,

    /// When you attack. Includes both players and mobs. On Spigot/Paper: when any player attacks.
    /// - `event_player` - You, the [player](https://wiki.tutla.net/tums/scripting/types/player) (on Spigot/Paper, the player attacking)
    /// - `event_entity` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity) that was attacked
    ATTACK,

    // server side
    /// When the server has started: a dedicated server, or the one inside a singleplayer game. On Spigot/Paper, right after every script has been loaded.
    SERVER_START,

    // server side, on every loader
    /// When a player joins the server.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    PLAYER_JOIN,
    /// When a player leaves the server.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    PLAYER_QUIT,
    /// When a player sends a chat message.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_message` - What they said
    PLAYER_CHAT,
    /// When a player runs a command.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_command` - The command, without the `/`
    PLAYER_COMMAND,
    /// When a player dies.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_cause` - What did it, like `fall`, `player_attack` or `lava`
    /// - `event_attacker` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity) that did it, or `nothing`
    PLAYER_DEATH,
    /// When a player respawns after dying.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    PLAYER_RESPAWN,
    /// When a player jumps.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    PLAYER_JUMP,
    /// When a player starts or stops sneaking.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_sneaking` - `true` if they started, `false` if they stopped
    PLAYER_SNEAK,
    /// When a player starts or stops sprinting.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_sprinting` - `true` if they started, `false` if they stopped
    PLAYER_SPRINT,
    /// When a player gets into a bed.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    PLAYER_SLEEP,
    /// When a player gets out of a bed.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    PLAYER_WAKE,
    /// When a player goes to another world, like the nether.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_from` - The world they left, like `minecraft:overworld`
    /// - `event_to` - The world they are in now
    WORLD_CHANGE,
    /// When a player's gamemode changes.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_old_gamemode` - The gamemode before, like `survival`
    /// - `event_gamemode` - The gamemode now
    GAMEMODE_CHANGE,
    /// When a player's experience level changes.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_old_level` - The level before
    /// - `event_level` - The level now
    LEVEL_CHANGE,
    /// When a player breaks a block.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_block` - The [block](https://wiki.tutla.net/tums/scripting/types/block), like `minecraft:stone`
    /// - `event_x`, `event_y`, `event_z` - Where the block is
    BLOCK_BREAK,
    /// When a player places a block.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_block` - The [block](https://wiki.tutla.net/tums/scripting/types/block), like `minecraft:stone`
    /// - `event_x`, `event_y`, `event_z` - Where the block is
    BLOCK_PLACE,
    /// When a player right clicks a block.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_block` - The [block](https://wiki.tutla.net/tums/scripting/types/block), like `minecraft:chest`
    /// - `event_x`, `event_y`, `event_z` - Where the block is
    BLOCK_USE,
    /// When a player right clicks with an item in their main hand. If they are aiming at a block that reacts to the click there is only `block_use`. On Spigot/Paper, only when they are not aiming at a block at all.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_item` - The [item](https://wiki.tutla.net/tums/scripting/types/item), like `minecraft:ender_pearl`
    ITEM_USE,
    /// When a player drops an item.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_item` - The [item](https://wiki.tutla.net/tums/scripting/types/item), like `minecraft:dirt`
    /// - `event_amount` - How many
    ITEM_DROP,
    /// When a player picks up an item.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_item` - The [item](https://wiki.tutla.net/tums/scripting/types/item), like `minecraft:dirt`
    /// - `event_amount` - How many
    ITEM_PICKUP,
    /// When a player right clicks an entity.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_entity` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity)
    ENTITY_USE,
    /// When a player, mob or other living entity is hurt and survives it. A hit that kills is `player_death` or `entity_death`.
    /// - `event_entity` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity) that was hurt
    /// - `event_damage` - How much health it lost, 2 is one heart
    /// - `event_cause` - What did it, like `fall`, `player_attack` or `lava`
    /// - `event_attacker` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity) that did it, or `nothing`
    ENTITY_DAMAGE,
    /// When a mob or other living entity dies. For players there is `player_death`.
    /// - `event_entity` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity) that died
    /// - `event_cause` - What did it, like `fall`, `player_attack` or `lava`
    /// - `event_attacker` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity) that did it, or `nothing`
    ENTITY_DEATH,
    /// When the weather in a world changes.
    /// - `event_weather` - The weather now: `clear`, `rain` or `thunder`
    /// - `event_world` - The world, like `minecraft:overworld`
    WEATHER_CHANGE,
}
