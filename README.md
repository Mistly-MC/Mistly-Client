<div align="center">

<img src="https://mistly.cc/assets/icone.png" alt="Mistly" width="110" />

# Mistly Client

**The in-game side of Mistly, light as the mist.**

A mod for **Minecraft 1.7.10 to 26.4.1** (Fabric, and Forge for 1.7.10, 1.8.9, 1.12.2 and 1.20.1), downloaded by [Mistly Launcher](https://github.com/Mistly-MC/Mistly-Launcher) from the releases of this repository and installed in the profiles that support it.

[![Website](https://img.shields.io/badge/website-mistly.cc-8ab4f8?style=flat-square)](https://mistly.cc/)
[![Version](https://img.shields.io/github/v/release/Mistly-MC/Mistly-Client?label=version&style=flat-square)](https://github.com/Mistly-MC/Mistly-Client/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Mistly-MC/Mistly-Client/total?style=flat-square)](https://github.com/Mistly-MC/Mistly-Client/releases)
[![Java](https://img.shields.io/badge/written%20in-Java-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Fabric](https://img.shields.io/badge/loader-Fabric-DBD0B4?style=flat-square)](https://fabricmc.net/)
[![Forge](https://img.shields.io/badge/loader-Forge-1E2D40?style=flat-square)](https://files.minecraftforge.net/)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.7.10%20to%2026.4.1-62B47A?style=flat-square)](https://mistly.cc/#download)
[![Discord](https://img.shields.io/badge/Discord-join-5865F2?style=flat-square&logo=discord&logoColor=white)](https://discord.mistly.cc)
[![License](https://img.shields.io/badge/license-Misty%20(no%20resale)-blue?style=flat-square)](LICENSE.txt)

[**Download Mistly**](https://mistly.cc/#download) · [**Docs**](https://mistly.cc/docs) · [**Patch notes**](https://mistly.cc/patch-notes) · [**Releases**](https://github.com/Mistly-MC/Mistly-Client/releases) · [**Discord**](https://discord.mistly.cc) · [**Contact**](mailto:hi@mistly.cc) · [**Launcher**](https://github.com/Mistly-MC/Mistly-Launcher)

**Live status**

[![Status](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FMistly-MC%2FMistly-Status%2Fmain%2Fbadges/status.json&style=flat-square)](https://mistly-mc.github.io/Mistly-Status)
[![Mistly network](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FMistly-MC%2FMistly-Status%2Fmain%2Fbadges/mistly-network.json&style=flat-square)](https://mistly-mc.github.io/Mistly-Status/history/mistly-network)
[![Mist ID](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FMistly-MC%2FMistly-Status%2Fmain%2Fbadges/mist-id.json&style=flat-square)](https://mistly-mc.github.io/Mistly-Status/history/mist-id)
[![Mistly SMP](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FMistly-MC%2FMistly-Status%2Fmain%2Fbadges/mistly-smp.json&style=flat-square)](https://mistly-mc.github.io/Mistly-Status/history/mistly-smp)

</div>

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
src/                   the Fabric mod (1.16.5 to 26.4.1), one source for every version (Stonecutter),
                       also built for Forge 1.20.1 (build.forge.gradle.kts)
legacy/                older Minecraft versions, each with its own sources and Gradle
├── fabric-1.14-1.15/  Fabric 1.14.4 and 1.15.2
├── forge-1.12.2/      Forge 1.12.2
├── forge-1.8.9/       Forge 1.8.9
└── forge-1.7.10/      Forge 1.7.10
rust/
├── audio/             mistly-audio.exe, the clips' sound on Windows (put in the Fabric jars)
└── horizon/           Mistly Client for Horizon (Minecraft rewritten in Rust)
.github/               CI (build and translations on every pull request), release workflow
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
