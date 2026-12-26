# Mistly Client for Forge 1.7.10

Mistly Client for **Minecraft 1.7.10 with Forge** (10.13.4.1614). The main project can't reach this version (another loader, Java 8, other class names), so it has its own sources, made from the 1.8.9 ones.

- The screens (loading, main menu, grid of modules, wardrobe…) are the ones of every version: `../../shared`, drawn by `compat/Painter.java`. `ui/Spots.java` gives them the mouse and the keyboard, which this game's buttons know nothing of
- It hooks into the game with mixins. Mixin 0.7 is inside the jar and started by its coremod (1.7.10 does not load a jar with a tweak class as a mod): the players need nothing more. A hook that cannot apply (under OptiFine for example) only turns its feature off (`defaultRequire: 0`)
- The loading screen takes the place of Forge's, which starts before any mod, on its own thread and in its own OpenGL context (`mixin/loading/`, `menu/MistyLoading.java`): nothing there may use the game. Where it cannot, Forge's has the Mistly colours, written in `config/splash.properties` by `features/Splash.java`; a file the player changed is left alone
- The badge before the names of the Mistly players is a character of the game's font (`U+E000`, in `assets/minecraft/textures/font/unicode_page_e0.png`)
- The settings are in `config/misty-client.json` of the game folder, the texts in `assets/misty/lang`
- The version of the releases is the main project's (`mod.version` of `../../stonecutter.properties.toml`)

What differs from the newer versions:

- No clips, custom crosshair, offline skins nor list of accounts. Mods opens Forge's list, and there is no Realms
- What 1.7.10 does not have is left out: totems, shields, end crystals, shulker boxes, titles (CubeCraft's game ends are read in the chat only), slim arms and the layers of the skins, item models (short swords shrink the sword in hand instead)
- The player list only has names: the Mistly badge there, and the network, see the players loaded around you
- The game tints the enchantment glint purple, so some of the colours picked come out darker

## Build

Gradle runs on Java 17 to 21 (not newer); the mod is compiled with a JDK 8 that Gradle downloads.

```bash
./gradlew build      # build/libs/misty-client-<version>+mc1.7.10.jar
./gradlew runClient  # the game with the mod
```

It is built with [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) (the GT New Horizons tool), so it needs neither ForgeGradle 1.2 nor a Gradle of 2014.

## Layout

```
src/main/java/online/mistylauncher/legacy/
├── MistlyClient.java   entry point (@Mod)
├── MistlyCoremod.java  starts Mixin before the game loads
├── Config.java         settings (config/misty-client.json)
├── Presets.java        the five presets
├── Events.java         what the mod does at the game's moments (called by the mixins)
├── Keys.java           the keys: grid of modules, zoom, fullbright, emotes, answer
├── compat/             draws the shared screens in this game, and what 1.7.10 lacks for the code it shares with 1.8.9 (GlStateManager, the vertex builder, the player list's ids)
├── features/           combat, zoom, fullbright, visuals, world lines, CubeCraft, emotes, music and flag, cosmetics
├── mixin/              the hooks into the game (mixins.mistlyclient.json, and mixins.mistlyclient.loading.json for Forge's loading screen)
├── hud/                HUD modules, their placement and the editor
├── menu/               the loading, the main menu, and its clouds behind the game's own menus
├── achievements/       the Minecraft achievements got (grid, cheat watch, kept on the site)
├── net/                the Mistly network and the badge
└── ui/                 the grid, the wardrobe and the other screens
src/main/resources/assets/misty/       textures (the same files as the main project's), shaders, translations
src/main/resources/assets/minecraft/   the look of the game's buttons and lists, the badge's font page, the motion blur program
```

## License

[Misty License](../../LICENSE.txt), like the rest of Mistly Client. It is copied in the jar as `LICENSE_misty-client.txt`.
