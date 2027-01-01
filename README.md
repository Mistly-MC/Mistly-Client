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

- **Loading screen and main menu**: the night landscape of the launcher goes by while the game loads, with the memory and the processor it takes, then the menu opens over it, laid out like Minecraft's own. A button in the corner switches to another menu, where your character stands waist-deep in a sea of clouds and looks at the mouse. Your friends, Mistly Network and Mist ID are one click away in both. The game's own menus take the same look (all of it can be turned off)
- **HUD**: FPS, ping (coloured by latency), CPS, reach (coloured by distance), combo, coordinates, keystrokes, armor, clock and more. Right Shift in game opens the editor: drag a module and it lines up with a grid, with the others and with the edges (hold Alt to put it anywhere), drag a corner or scroll to resize it, right-click for its settings. The inventory key opens a tray with all of them, to add one or to put it away. Several can be moved together, and everything can be undone
- **Chat**: move and resize the game's chat like any module, select its messages with the mouse and copy them
- **Everything on a grid**: "Modules" in the editor, the gear in the main menu. Each module has a tile that shows what it does: a click turns it on or off, its gear opens its settings. There is a search, five presets and the achievements
- **Misty badge**: the Misty cloud in front of the Misty players, in the player list and in the chat
- **Misty cosmetics**: the Misty cape and elytra equipped in the launcher, on you and on the other Misty players

Settings and presets are the same in every version and modpack: they are kept in `client-settings`, in the folder of the launcher, with a copy in `config/misty-client.json` of the profile.

## Build

Requirements: JDK 25.

```bash
./gradlew build            # build/libs/misty-client-<version>+mc<minecraft>.jar
./gradlew :26.3:runClient  # starts the game with the mod, in this version of Minecraft
```

How the mod is made, and what to know before changing it: [AGENTS.md](AGENTS.md).

The launcher ([Mistly-MC/Mistly-Launcher](https://github.com/Mistly-MC/Mistly-Launcher)) downloads the mod from the latest release of this repository. Publishing a release runs `.github/workflows/release.yml`, which builds every Minecraft version and attaches the jars and `misty-client.json` (each jar with the Minecraft versions it runs on) to the release.

## How it talks to the launcher and to the site

- The launcher starts the game with `-Dmisty.launcher.dir=<Misty data folder>` and writes `client.json` there (`{"cosmetic": "misty_cape"}`). The mod reads it again when it changes, so a cape equipped in the launcher shows up without restarting the game.
- **Misty network** (`mistly.cc/api/client`, can be turned off in the settings): the mod proves the Minecraft account the way a server does (`joinServer` at Mojang, checked by the site with `hasJoined`: the Minecraft token never leaves the game), then sends a sign of life every minute with the cosmetic worn, and asks which players of the current server are online with Misty. Offline accounts cannot be proven: they keep the menu, the HUD and their own cape, but are not shown to others.

## Layout

```
src/                   the Fabric mod (1.16.5 to 26.4.1), one source for every version (Stonecutter),
                       also built for Forge 1.20.1 (build.forge.gradle.kts)
shared/                the interface's drawing and screens, the same in every version (plain Java 8)
art/                   what its pictures are made from (font, icons, Blockbench clouds) and the scripts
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
├── compat/            the loader, what changes between two versions, the drawing
├── config/            settings, link with the launcher
├── net/               Misty network (who plays with Misty, what they wear)
├── cosmetics/         Misty cape and elytra
├── social/            Misty badge (player list, chat)
├── hud/               HUD modules, their placement and the editor
├── features/          what one turns on: zoom, clips, crosshair, emotes, auto GG…
├── achievements/      the achievements
├── menu/              loading screen, main menu, background of the game's menus
├── ui/                the grid and the other screens
└── mixin/             hooks into the game
src/main/resources/assets/misty/   textures, badge font, translations (en, fr, es, it, ru)
```

`textures/cape/misty.png` is the texture the launcher draws in its Skin tab (`skins::texture_misty`); a launcher test checks they stay identical.

## License

[Misty License](LICENSE.txt): free to use, modify, share and contribute to, but it may not be sold. Versions published before this license remain under MIT.
