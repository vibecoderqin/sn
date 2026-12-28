# SuperNuker

A client-side Fabric utility for configuring and running block-destruction tasks across multiple cuboid regions.

## Compatibility

This release is built for **Minecraft 26.2** and requires a Fabric client.

| Requirement | Version |
| --- | --- |
| Minecraft | 26.2 (mod metadata: `~26.2`) |
| Fabric Loader | 0.19.0 or newer |
| Fabric API | Required; install a build compatible with Minecraft 26.2 |
| owo-lib | 0.13.0 or newer |
| Java | 25 or newer |

The mod is marked as **client-only** in its Fabric metadata. It is not a server-side mod.

## Installation

1. Install Minecraft 26.2 with Fabric Loader 0.19.0 or newer.
2. Install a matching Fabric API build.
3. Install owo-lib 0.13.0 or newer for Minecraft 26.2.
4. Download `supernuker-1.0.0.jar` from the [GitHub Releases page](https://github.com/vibecoderqin/sn/releases/tag/v1.0.0).
5. Put the JAR in the `mods` folder of the Fabric game directory.
6. Start the Fabric client.

## Getting started

- Press **M** to toggle SuperNuker on or off.
- Press **N** to open the SuperNuker configuration screen.
- In the screen, add one or more cuboid regions (cubes), define each region's two corners, configure the block filter and breaking options, then save.
- Choose **WHITELIST** to target only the block IDs in the list, or **BLACKLIST** to exclude listed block IDs.
- Configure the action, direction, processing order, tick period, blocks per period, replacement chance, and optional HUD / NoSwing behaviour to suit the task.

The key bindings and command aliases are registered by the client entrypoint. If the **hold to activate** option is enabled, activation follows the configured hold behaviour rather than acting as a simple toggle.

## Chat commands

The short command prefix is `/sn`; `/supernuker` is also registered as an alias.

| Command | Purpose |
| --- | --- |
| `/sn` or `/sn gui` | Open the configuration screen |
| `/sn toggle` | Toggle the mod |
| `/sn on` / `/sn off` | Enable or disable the mod |
| `/sn status` | Show current status |
| `/sn cube add` | Add a cuboid region |
| `/sn cube list` | List configured regions |
| `/sn cube remove <index>` | Remove a region |
| `/sn cube pos1 <index> [x y z]` | Set the first corner |
| `/sn cube pos2 <index> [x y z]` | Set the second corner |
| `/sn list mode <WHITELIST|BLACKLIST>` | Select the block-filter mode |
| `/sn list add <block-id>` | Add a block ID to the filter |
| `/sn list remove <block-id>` | Remove a block ID from the filter |
| `/sn list clear` | Clear the filter |
| `/sn list show` | Display filter entries |

For the corner commands, coordinates are optional; when omitted, the current player block position is used.

## Features

- Multiple cuboid region selection and configuration.
- Whitelist and blacklist block filters.
- Configurable break action and direction.
- Configurable processing order, tick period, blocks per period, and replacement chance.
- Optional mining timer and temporary boost settings.
- Include-air option, hold-to-activate behaviour, NoSwing options, and HUD status display.
- Chat feedback and saved configuration.

## Source code availability

The supplied `supernuker-1.0.0.jar` contains compiled Java class files and mod resources, but does **not** contain the original Java source files or build scripts. Accordingly, this repository currently includes the supplied compiled mod release, not a reconstructed or verified source project. See [SOURCE_CODE_STATUS.md](SOURCE_CODE_STATUS.md).

## License

This project is distributed under the MIT License. See [LICENSE](LICENSE).
