# KloberTrims

KloberTrims is a client-side Fabric mod that previews and renders cosmetic armor trims on player avatars. Cosmetic selections are stored separately from armor items and never modify gameplay data.

## Supported versions

| Minecraft | Status | Java | Fabric Loader | Fabric API |
| --- | --- | --- | --- | --- |
| **26.1** | Supported; build-verified | 25 | 0.20.1 | 0.155.3+26.1.2 |
| **26.2** | Supported; build-verified | 25 | 0.20.1 | 0.161.0+26.2 |
| **26.3** | Supported; build-verified | 25 | 0.20.1 | 0.167.0+26.3 |

Each Minecraft release uses a separate jar. Install only the jar matching your game version.

## Features

- Opens the editor with the **K** key by default. Use **Options → Controls → Key Binds → KloberTrims** to rebind it and the toggles.
- Separate helmet, chestplate, leggings and boots settings.
- Vanilla trim pattern icons and material icons, plus a custom color mode with an HSV picker and validated `#RRGGBB` input. Minecraft 26.1 and 26.2 approximate a chosen custom color using the closest built-in trim material palette; 26.3 renders the selected color directly.
- A live, skin-aware 3D player preview with equipped armor; moving the cursor over the preview rotates the model. Selecting a slot changes the focused piece label and shows current trim controls.
- Disables controls for a worn piece that already has a real vanilla trim. That vanilla trim takes priority; KloberTrims will neither replace nor remove it.
- Global overlay toggle and per-piece toggles.
- Optional sharing with other KloberTrims clients through the server-side relay described below.

## Build

Install a JDK 25 and use the included Gradle wrapper. Build each target separately:

```sh
./gradlew build -Ptarget_minecraft=26.1
./gradlew build -Ptarget_minecraft=26.2
./gradlew build -Ptarget_minecraft=26.3
```

On Windows, use `gradlew.bat` instead of `./gradlew`. The distributables are:

- `build/libs/klobertrims-mc26.1-1.0.0.jar`
- `build/libs/klobertrims-mc26.2-1.0.0.jar`
- `build/libs/klobertrims-mc26.3-1.0.0.jar`

The matching sources jars are emitted alongside them. The default target is 26.3 (`minecraft_version` in `gradle.properties`); override it with `-Ptarget_minecraft` as shown above.

## Install

1. Install Fabric Loader and Fabric API matching your Minecraft version from the supported versions table.
2. Download the corresponding `klobertrims-mc<version>-1.0.0.jar` release asset and place it in that instance's `mods` directory.
3. Launch the game and press **K** to open the trim editor.

## Local configuration

Settings are saved as UTF-8 JSON in `config/klobertrims.json`, keyed by player UUID so different accounts on one installation have independent selections. Writes use a temporary file and atomic replacement when available. Invalid JSON is backed up and ignored instead of breaking startup. The file stores trim pattern/material ids, custom RGB values, enabled flags, and sharing preferences; no armor stack or vanilla item component is written.

The JSON configuration is local to the installation and is not uploaded to a service. Sharing is an explicit in-game option and defaults on; turn off **Sharing** in the editor to stop publishing your selection.

## Multiplayer visibility and limitations

KloberTrims uses **Fabric custom-payload networking with an optional server-side relay**, not direct client-to-client packets. The common mod entrypoint registers relay payloads; a server must also have KloberTrims installed for sharing to work. Modded clients handshake, then send only their cosmetic configuration. The server caches it in memory for the current session and relays it only to other clients that completed the KloberTrims handshake. Late joiners receive a snapshot; disconnects and opting out clear the sender's shared state. Updates are size-limited and rate-limited.

No trim packets are sent to vanilla-only clients. They see ordinary armor, and their clients do not need the mod. A vanilla or unmodded server does not relay anything, so a modded client still sees its own cosmetic trims locally but will not see others' KloberTrims selections there. The server cache is ephemeral and contains cosmetic JSON only; it never changes armor items, player inventory, protection, durability, enchantments, crafting or vanilla trim data.

As with all client-rendered cosmetics, only KloberTrims users can see the overlay. It provides no gameplay benefit and does not grant authority over server state.

## Existing vanilla trims

A real vanilla trim component always wins. KloberTrims checks the currently equipped piece and disables its editor controls while the real trim is present. Rendering also refuses to overlay any stack that contains a vanilla trim component. Removing or changing the real trim on the armor makes the cosmetic controls available again; KloberTrims does not alter the real trim.

## Keybind defaults

| Action | Default |
| --- | --- |
| Open editor | K |
| Toggle all cosmetic trims | J |
| Toggle helmet | `[` |
| Toggle chestplate | `]` |
| Toggle leggings | `;` |
| Toggle boots | `'` |

Defaults are chosen outside Minecraft's commonly used movement/inventory controls. All are rebindable in the Controls screen.

## Version-specific API layout

The project shares its common logic, networking and most client UI, while version-specific source sets handle Minecraft API differences in the trim renderer, custom palette integration, key input naming, screen opening and mixin configuration. The build produces a separate artifact with matching metadata and dependency configuration for each game version; one jar is not intended to span multiple Minecraft versions.

## License

MIT. See [LICENSE](LICENSE).
