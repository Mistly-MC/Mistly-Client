# Misty Client

The in-game side of the Misty launcher: a Fabric mod for **Minecraft 1.21.1, 1.21.11  to 26.4**, built into `Misty.exe` and installed by the launcher in the profiles that support it (Fabric, same Minecraft version).

- **Misty main menu**: replaces the Minecraft title screen (can be turned off)
- **HUD**: FPS, ping (coloured by latency), CPS, reach (coloured by distance), combo, coordinates, keystrokes, armor, clock. Right Shift opens the editor: drag to move, click to turn on or off, scroll to resize, right-click to reset
- **Misty badge**: the Misty cloud in front of the Misty players, in the player list and in the chat
- **Misty cosmetics**: the Misty cape and elytra equipped in the launcher, on you and on the other Misty players

Settings: the cloud button of the main menu, or "Misty settings" in the pause menu. They are kept in `config/misty-client.json` of the profile.

## Build

Requirements: JDK 25.

```bash
./gradlew build      # build/libs/misty-client-<version>+mc<minecraft>.jar
./gradlew runClient  # starts the game with the mod
```

The launcher ([Mistly-MC/Mistly-Launcher](https://github.com/Mistly-MC/Mistly-Launcher)) downloads the mod from the latest release of this repository. Publishing a release runs `.github/workflows/release.yml`, which builds every Minecraft version and attaches the jars and `misty-client.json` (each jar with the Minecraft versions it runs on) to the release.

## How it talks to the launcher and to the site

- The launcher starts the game with `-Dmisty.launcher.dir=<Misty data folder>` and writes `client.json` there (`{"cosmetic": "misty_cape"}`). The mod reads it again when it changes, so a cape equipped in the launcher shows up without restarting the game.
- **Misty network** (`mistly.cc/api/client`, can be turned off in the settings): the mod proves the Minecraft account the way a server does (`joinServer` at Mojang, checked by the site with `hasJoined`: the Minecraft token never leaves the game), then sends a sign of life every minute with the cosmetic worn, and asks which players of the current server are online with Misty. Offline accounts cannot be proven: they keep the menu, the HUD and their own cape, but are not shown to others.

## Layout

```
src/                   the Fabric mod (1.16.5 to 26.4), one source for every version (Stonecutter)
legacy/                older Minecraft versions, each with its own sources and Gradle
├── fabric-1.14-1.15/  Fabric 1.14.4 and 1.15.2
├── forge-1.12.2/      Forge 1.12.2
├── forge-1.8.9/       Forge 1.8.9
├── forge-1.7.10/      Forge 1.7.10
└── forge-1.6.4/       Forge 1.6.4 (not released)
rust/
├── audio/             mistly-audio.exe, the clips' sound on Windows (put in the Fabric jars)
└── horizon/           Mistly Client for Horizon (Minecraft rewritten in Rust)
.github/               release workflow and the script that writes misty-client.json
```

```
src/main/java/online/mistylauncher/client/
├── MistyClient.java   entry point
├── config/            settings, link with the launcher
├── net/               Misty network (who plays with Misty, what they wear)
├── cosmetics/         Misty cape and elytra
├── social/            Misty badge (player list, chat)
├── hud/               HUD modules, their placement and the editor
├── menu/              Misty main menu
├── ui/                colours, buttons, settings screen
└── mixin/             hooks into the game
src/main/resources/assets/misty/   textures, badge font, translations (en, fr, es, it, ru)
```

`textures/cape/misty.png` is the texture the launcher draws in its Skin tab (`skins::texture_misty`); a launcher test checks they stay identical.

## License

[Misty License](LICENSE.txt): free to use, modify, share and contribute to, but it may not be sold. Versions published before this license remain under MIT.
