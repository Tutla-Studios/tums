# Tums
A Minecraft mod and plugin that makes Minecraft development simpler
---

Tums is a Minecraft project that simplifies Minecraft development by introducing a simple, user-friendly language based on [Tusan](https://wiki.tutla.net/tusan). It runs on **Fabric**, **NeoForge** and **Spigot/Paper**, so the same scripts work in your client, on a modded server or on a plugin server. A few things are only there on some of them, and the docs say so where that is. It was initially meant to be an extension for [CCS](https://wiki.tutla.net/ccs)

## How to install

1. Download the latest version from [Modrinth](https://modrinth.com/mod/tums). The same jar works on every loader, and is for Minecraft 26.4.1.
2. Put it in the right folder:

| Loader       | Put it in  | Scripts go in                                |
|--------------|------------|----------------------------------------------|
| Fabric       | `mods/`    | `[YOUR MINECRAFT FOLDER]/tums/scripts/`      |
| NeoForge     | `mods/`    | `[YOUR MINECRAFT FOLDER]/tums/scripts/`      |
| Spigot/Paper | `plugins/` | `[YOUR SERVER FOLDER]/plugins/Tums/scripts/` |

On Fabric you also need [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods/` folder. NeoForge and Spigot/Paper need nothing else.

3. Start Minecraft and enjoy the simplicity of Tums! It makes the scripts folder the first time it runs.

## How to write scripts?

Scripting in tums is relatively simple and includes a system to introduce custom syntax via mods and plugins. To start writing a script, simply create a new file with a `.tsn` extension in your loader's scripts folder (see the table above). Here is a basic example of a script:

```lua
on player_join
    send "Welcome, " + event_player to event_player
    give ITEM_DIAMOND, 5 to event_player
end
```

Scripts are read when the game or the server starts, so restart it after changing one.

Here is a bit more of what they can do:

```lua
# a sword of your own
create item ITEM_DIAMOND_SWORD as sword
change sword's name to "Excalibur"
change sword's ENCHANTMENT_SHARPNESS to 5

on player_command
    if event_command == "excalibur" then
        give sword to event_player
        change event_player's EFFECT_SPEED to {level: 2, duration: 30 seconds}
    end
end
```

**To start learning in detail, read [Scripting](https://wiki.tutla.net/tums/scripting/). To look something up, use the [Reference](https://wiki.tutla.net/tums/reference/)**

## For developers

Tums is fully open source and contains API support for creating custom syntax and expanding the language or [creating your own language](https://wiki.tutla.net/tums/developer/creating-your-own). The API is the same on every loader: register your syntax through `TumsAPI`.

### Fabric / NeoForge mods

1. Download the mod and put it in `[PROJECT FOLDER]/libs/`
```yaml
├── build.gradle
├── libs
│   └── tums-1.1.0-26.4.1.jar <-- here!
├── settings.gradle
└── src
```
2. Add it as a dependency in `build.gradle` under the `dependencies` section.
```cpp
dependencies {
    // Fabric
    implementation files("libs/tums-1.1.0-26.4.1.jar") // <---- HERE!

    // NeoForge
    implementation files("libs/tums-1.1.0-26.4.1.jar") // <---- HERE!
}
```
3. Make your mod depend on Tums and register your syntax through `TumsAPI`, before Tums reads its scripts. [Getting started](https://wiki.tutla.net/tums/developer/) shows how on both loaders.

### Spigot / Paper plugins

1. Add the plugin jar as a `compileOnly` dependency and put it in your server's `plugins` folder.
```cpp
dependencies {
    compileOnly files("libs/tums-1.1.0-26.4.1.jar")
}
```
2. Depend on it in your `plugin.yml`:
```yaml
depend: [Tums]
```
3. Register custom syntax in your `onEnable` using `TumsAPI.getGlobalTusan()` (or `TumsPaper.getTusan()`). Scripts run on the first server tick, after every plugin is enabled. Read more in the [Spigot / Paper docs](https://wiki.tutla.net/tums/developer/paper).

### Project layout

| Module         | Contents                                                                      |
|----------------|-------------------------------------------------------------------------------|
| `src/core`     | Pure-Java Tusan lexer/interpreter and the Tums language (no Minecraft deps)  |
| `src/common`   | Architectury common code (Minecraft-dependent, loader-agnostic)               |
| `src/fabric`   | Fabric entrypoints, events and mixins                                         |
| `src/neoforge` | NeoForge entrypoints and events                                               |
| `src/paper`    | Spigot/Paper plugin: its entrypoint, events, effects and types                |
| `tests`        | Scripts that test the language, run on every loader with `./scripts/test.sh`  |
| `docs`         | The [wiki](https://wiki.tutla.net/tums), mostly made by `./scripts/generate.sh` |

Build everything with `./gradlew build`. The universal jar ends up in `builds/`, and each module's own jar in `src/<module>/build/libs/`.

Read the full developer docs in the [Tums API documentation](https://wiki.tutla.net/tums/developer/).

---

## 💬 Support, Tracking & More

- 💬 Join our [**Discord**](https://discord.tutla.net) for sneak peeks & community support
- ⭐ Star us on [**GitHub**](https://github.com/TutlaMC/tums)
- 🌐 Visit our [**Website**](https://tutla.net) for updates
- 💙 Contribute by [**donating**](https://donatr.ee/tutlamc)

Think we’re missing something? **Contribute on [GitHub](https://github.com/TutlaMC/tums)**

---

## 🧪 Other Tutla Studio Projects

- ⚔️ [**PvP+**](https://modrinth.com/plugin/pvp+plugin) – A Comprehensive PvP Plugin for Paper servers
- 🛡️ [**LeaveBind!**](https://modrinth.com/mod/leavebind) – Leave the server with a click of a button
- 🧾 [**Leave This, GoBack!**](https://modrinth.com/mod/leave-this-go-back) – Pressing on a slot twice returns you back to the previous slot. Useful for attribute swapping / quick tool swapping / mace pvp 