# KloberTrims

KloberTrims is a client-side Fabric mod that previews and renders cosmetic armor trims on player avatars. Cosmetic selections are stored separately from armor items and never modify gameplay data.

## Supported versions

| Minecraft | Status | Java | Fabric toolchain |
| --- | --- | --- | --- |
| **26.3** | Supported; build-verified | 25 | Loader 0.20.1, Fabric API 0.167.0+26.3, Loom 1.19.4 |
| **1.21.11** | Not supported by this release | 21 | Requires a separate source/build target |

Do not install the 26.3 jar on Minecraft 1.21.11. Minecraft 26.3 and 1.21.11 have distinct rendering, GUI, palette and networking APIs, and the 26.3 sources do not compile against the 1.21.11 API. The 1.21.11 port is pending; this repository does not claim compatibility until a separate target has been implemented and verified.

## Features

- Opens the editor with the **K** key by default. Use **Options → Controls → Key Binds → KloberTrims** to rebind it and the toggles.
- Separate helmet, chestplate, leggings and boots settings.
- Vanilla trim pattern icons and vanilla trim material icons, plus a custom color mode with an HSV picker and validated `#RRGGBB` input.
- A live, skin-aware 3D player preview with equipped armor; moving the cursor over the preview rotates the model. Selecting a slot changes the focused piece label and shows current trim controls.
- Disables controls for a worn piece that already has a real vanilla trim. That vanilla trim takes priority; KloberTrims will neither replace nor remove it.
- Global overlay toggle and per-piece toggles.
- Optional sharing with other KloberTrims clients through the server-side relay described below.

## Build

Install a JDK 25 and use the included Gradle wrapper:

```sh
./gradlew build
```

On Windows:

```bat
gradlew.bat build
```

The distributable is created at `build/libs/klobertrims-1.0.0.jar` (the version can be changed in `gradle.properties`). The sources jar is also emitted. Build and installation instructions in this release apply to Minecraft 26.3 only.

## Install

1. Install Fabric Loader for Minecraft 26.3 and add the matching Fabric API release.
2. Copy `build/libs/klobertrims-1.0.0.jar` into the instance's `mods` directory.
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

This release is a single Minecraft 26.3 target using the non-remapping Fabric Loom plugin and Mojang's non-obfuscated game classes. A 1.21.11 target cannot share the current GUI, client renderer, custom color palette mixin or payload registration sources. When implemented, it must use its own Loom remapping setup, mappings, dependencies, source set and version-specific Fabric metadata; do not try to make one binary span both versions.

## License

MIT. See [LICENSE](LICENSE).
