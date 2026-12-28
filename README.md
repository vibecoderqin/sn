# SuperNuker

A client-side Fabric utility for configuring and running block-destruction tasks across multiple cuboid regions.

## Compatibility

This release targets **Minecraft 26.2** and a Fabric client.

| Requirement | Version |
| --- | --- |
| Minecraft | 26.2 |
| Fabric Loader | 0.19.3 (mod metadata accepts 0.19.0 or newer) |
| Fabric API | 0.155.2+26.2 |
| owo-lib | 0.13.1+26.2 |
| Java | 25 or newer |

SuperNuker is marked as **client-only** in its Fabric metadata. It is not a server-side mod.

## Installation

1. Install Minecraft 26.2 with Fabric Loader 0.19.3 or newer.
2. Install Fabric API 0.155.2+26.2.
3. Install owo-lib 0.13.1+26.2.
4. Download `supernuker-1.0.0.jar` from the [GitHub Releases page](https://github.com/vibecoderqin/sn/releases/tag/v1.0.0).
5. Put the JAR in the `mods` folder of the Fabric game directory.
6. Start the Fabric client.

## Controls

- Press **M** to toggle SuperNuker on or off.
- Press **N** to open the SuperNuker configuration screen.

The key bindings can be changed through Minecraft's Controls menu.

## Getting started

1. Open the configuration screen with **N**.
2. Add one or more cuboid regions and set each region's two corners.
3. Configure the block filter. **WHITELIST** targets only the listed block IDs; **BLACKLIST** excludes listed block IDs.
4. Choose the breaking action, direction, processing order, tick period, blocks per period, and optional behaviour such as the mining timer, temporary boost, HUD indicator, and NoSwing.
5. Enable SuperNuker with **M**. When the hold-to-activate option is enabled, it only stays active while the activation key is held.

Configuration is saved in the `config/supernuker/config.json` file.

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
| `/sn cube pos1 <index> [x y z]` | Set the first corner (defaults to your block position) |
| `/sn cube pos2 <index> [x y z]` | Set the second corner (defaults to your block position) |
| `/sn pos1` / `/sn pos2` | Set the next corner in sequence |
| `/sn list mode <WHITELIST|BLACKLIST>` | Select the block-filter mode |
| `/sn list add <block-id>` | Add a block ID to the filter |
| `/sn list remove <block-id>` | Remove a block ID from the filter |
| `/sn list clear` / `/sn list show` | Clear or display the filter |

Additional settings can be changed using `/sn set`, including `order`, `action`, `direction`, `noswing`, `period`, `blocks`, `chance`, `chanceblocks`, `boost`, `boostinterval`, `boostduration`, `boostblocks`, `timer`, `includeair`, `hold`, `message`, `feedback`, and `hud`. Boolean settings take `true` or `false`; see the in-game screen for descriptions.

## Build from source

The original Java sources and Fabric resources are included in this repository:

- Java sources: `src/client/java/`
- Fabric metadata and mixin configuration: `src/main/resources/`
- Gradle build: `build.gradle`, `settings.gradle`, and `gradle.properties`

Requirements: JDK 25 and an installed Gradle version compatible with the Fabric Loom version declared in `gradle.properties`. The upstream project did not include a Gradle Wrapper, so run the build with your locally installed Gradle:

```bash
gradle build
```

The mod JAR and sources JAR are produced under `build/libs/`.

The Gradle build pins the Minecraft 26.2 owo-lib artifact through the Modrinth Maven repository. The mod's Fabric metadata also declares Fabric Loader, Fabric API, owo-lib, and Java requirements.

## Source provenance

The original source project was imported from [vibecoderqin/kodari-202612-yu1x4esn](https://github.com/vibecoderqin/kodari-202612-yu1x4esn). The source Java files and resources are copied without modification; source provenance and the original upstream commit are documented in [UPSTREAM_SOURCE.md](UPSTREAM_SOURCE.md).

## License

This project is distributed under the MIT License. See [LICENSE](LICENSE).
