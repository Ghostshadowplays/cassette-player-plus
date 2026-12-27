# Cassette Player Plus

Record a disc, put together a mixtape and listen through headphones or a boombox. The mod supports vanilla discs and modded discs that expose compatible jukebox data.

![A player with wired headphones between the boombox and tape duplicator](docs/headphones.png)

## Installation

Use Java 21 and install **one** JAR matching your Minecraft version in the instance's `mods` folder. Replace the older copy of the mod. For multiplayer, use the same build on the server and each client.

| Minecraft | NeoForge used for testing | JAR |
| --- | --- | --- |
| 1.21.1 | 21.1.218 | `cassette_player_plus-mc1.21.1-3.4.jar` |
| 1.21.11 | 21.11.48 | `cassette_player_plus-mc1.21.11-3.4.jar` |

These builds target those two exact Minecraft releases. Each version has its own rendering, registry and save APIs.

## Recording and copying

1. Craft a blank cassette with a music disc. Recording consumes the disc.
2. Combine two to five recorded singles in the crafting grid to make a mixtape. The tracks follow grid order. This uses up the singles, so copy any you want to keep first.
3. Place a **Tape Duplicator** and right-click it while holding a recorded cassette or mixtape in either hand. Each copy costs one blank cassette from your inventory. You keep the original, and the copy retains the name, track order and tape colour.

Craft the duplicator in a 3 × 3 grid.

| Left | Centre | Right |
| --- | --- | --- |
| Iron ingot | Iron ingot | Iron ingot |
| Redstone dust | Copper ingot | Redstone dust |
| Blank cassette | Redstone comparator | Blank cassette |

## Portable player

Right-click the player to open it. Insert a cassette in the centre slot and press Play. The screen has a volume slider, repeat switch, previous and next track buttons, Stop and Eject. Leave room in your inventory to eject a tape.

Hold the player in either hand to wear the wired headphones. They are cosmetic, fit over a helmet and disappear when you put the player away. A loaded player can keep playing in your inventory.

| Default key | Action |
| --- | --- |
| K | Play from the start or stop your player or carried boombox |
| Comma / period | Previous / next track |
| Backspace | Stop all current cassette playback for you, including nearby boomboxes |
| Delete | Eject the tape while the player screen is open |
| O | Choose modern or retro player and tape textures |

Rebind these keys under **Options → Controls → Key Binds → Cassette Player Plus**.

## Boombox

- Right-click with a recorded cassette to insert it. Playback starts after the loading sound. Right-click again to start immediately.
- Right-click a loaded boombox to stop or restart it for everyone. Tap left-click in survival to skip a track locally.
- With both hands empty, sneak and right-click a playing boombox to carry it. Press **F** (Swap Hands) to carry it on your shoulder in third person. Swap back to carry it by the handle. Nearby players can hear it in either hand. Place it again to use the controls.
- Sneak and right-click a stopped boombox with empty hands to eject the cassette. Repeat on the empty boombox to pick it up.

The listening radius is 16 blocks. Backspace silences the current playback locally, including when you leave and come back. Restart the boombox to begin a new playback.

At night, a playing boombox can make nearby zombies and skeletons dance. Operators can toggle this with `/cassette_player_plus config enableBoomboxDancing false` or `true`.

## Building

Run the matching command from the repository root with a Java 21 JDK.

| Minecraft | PowerShell | Output |
| --- | --- | --- |
| 1.21.1 | `.\gradlew.bat build` | `build/libs/` |
| 1.21.11 | `.\gradlew.bat -p versions/1.21.11 build` | `versions/1.21.11/build/libs/` |

Use `./gradlew` on Linux or macOS. The 1.21.11 project shares resources and compatible Java classes from `src/main`. Its version-specific classes live in `versions/1.21.11/src/main`.

See the [Blockbench guide](blockbench/README.md) for the six editable models and texture sources.
