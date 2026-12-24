package net.tutla.tums.tums;

/// An event is something that happens in the game. With `on` your script does something every time it does:
///
/// ```lua
/// on left_click
///     print "you clicked!"
/// end
/// ```
///
/// The name can be written in lower case or in capitals. One script can have as many as it likes, also of the same event.
///
/// ## Variables in events
///
/// Most events tell more about what happened, in variables that start with `event_`. In `player_join` there is an `event_player`, and in `attack` there is the `event_entity` that was hit:
///
/// ```lua
/// on attack
///     if event_player's health <= 5 then
///         print "You are low!"
///     end
///     print "You hit " + event_entity
/// end
/// ```
///
/// What you can do with a player, an entity, an item and a block is on the pages about [types](https://wiki.tutla.net/tums/scripting/types/player).
///
/// An event can use the variables and functions of its script, but it gets a copy of the variables every time. What it changes is gone when it ends:
///
/// ```lua
/// set joins to 0
/// on player_join
///     set joins to joins + 1
///     print joins             # always 1.0
/// end
/// ```
///
/// What you made with `create` is an exception: there is only one of it, which all events share. So is a list that the argument of a [command](https://wiki.tutla.net/tums/scripting/commands#choices-that-change) points to.
///
/// ## When they run
///
/// - Events start once every script has loaded. One that happens earlier waits for that
/// - Every event runs on its own, next to the scripts, other events and the game. A `wait` in one does not hold up anything else
/// - In one script they begin in the order they happened. The next one begins when the one before is done, gets to a `wait` or `move`, or has taken a quarter of a second
/// - A script hears about an event after it happened, so it cannot stop it
/// - An `on` inside of another `on` does nothing
///
/// ## Client events
///
/// These are about you, and run on the client. *Fabric and NeoForge.* The ones that are there on Spigot/Paper too are about any player, and run on the server.
///
/// <!-- table events-client -->
///
/// ## Server events
///
/// These work on every loader: on a server, and in your own singleplayer world. Not while you play on someone else's server. They always run on the server, so [effects](https://wiki.tutla.net/tums/scripting/basic/effects#client-and-server) like `send` work the way they do there.
///
/// <!-- table events-server -->
///
/// @tums.title Events
/// @tums.summary Doing something when something happens in the game
public enum EventType {
    // client side
    /// When you press a key, in menus too. Holding it down counts once.
    /// - `event_key` - The key, like `a`, `space` or `left.shift`
    KEY_PRESS,
    /// When you press the left mouse button, in menus too. On Spigot/Paper: when a player left clicks the air or a block.
    /// - `event_player` - *Spigot/Paper only:* the [player](https://wiki.tutla.net/tums/scripting/types/player) who clicked
    LEFT_CLICK,
    /// When you let go of the left mouse button, in menus too.
    LEFT_RELEASE,
    /// When you press the right mouse button, in menus too. On Spigot/Paper: when a player right clicks the air or a block.
    /// - `event_player` - *Spigot/Paper only:* the [player](https://wiki.tutla.net/tums/scripting/types/player) who clicked
    RIGHT_CLICK,
    /// When you let go of the right mouse button, in menus too.
    RIGHT_RELEASE,
    /// When you press the middle mouse button, in menus too.
    MIDDLE_CLICK,
    /// When you let go of the middle mouse button, in menus too.
    MIDDLE_RELEASE,
    /// When you scroll up, in menus too.
    SCROLL_UP,
    /// When you scroll down, in menus too.
    SCROLL_DOWN,

    /// When you attack a player, a mob or another entity. On Spigot/Paper: when any player hurts one by hand.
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
    /// When a player runs a command. It can be one of your own: when the server has no such command and a script with this event has its name in quotes, like `if event_command == "kit" then`, the player is not told that it is unknown.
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
    /// When a player drops an item. What `give` leaves on the ground because it does not fit is not dropped by them.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_item` - The [item](https://wiki.tutla.net/tums/scripting/types/item), like `minecraft:dirt`
    /// - `event_amount` - How many
    ITEM_DROP,
    /// When a player picks up an item, or a part of it if not all of it fits.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_item` - The [item](https://wiki.tutla.net/tums/scripting/types/item), like `minecraft:dirt`
    /// - `event_amount` - How many
    ITEM_PICKUP,
    /// When a player right clicks an entity.
    /// - `event_player` - The [player](https://wiki.tutla.net/tums/scripting/types/player)
    /// - `event_entity` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity)
    ENTITY_USE,
    /// When a player, mob or other living entity is hurt and survives it, also with a totem. A hit that kills is `player_death` or `entity_death`.
    /// - `event_entity` - The [entity](https://wiki.tutla.net/tums/scripting/types/entity) that was hurt
    /// - `event_damage` - How much health it lost, 2 is one heart. Without what absorption took: a hit that only takes absorption is no event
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
