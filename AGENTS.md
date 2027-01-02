# Mistly Client: guide for agents and contributors

What you would get wrong by reading the code alone. Read it before a change, and correct it in the same change when it stops being true. `CLAUDE.md` only points here; `README.md` is for players, `CONTRIBUTING.md` for a first pull request.

## What it is

The in-game side of [Mistly Launcher](https://github.com/Mistly-MC/Mistly-Launcher): loading screen, main menu, HUD and its editor (Right Shift), grid of modules, wardrobe, friends, clips. A client-only mod in Java, for Minecraft 1.7.10 to 26.4.1, on Fabric, and on Forge for 1.7.10, 1.8.9, 1.12.2 and 1.20.1.

Players do not install it: the launcher downloads the jars of this repository's latest release, and `misty-client.json` tells it which jar runs on which Minecraft. So:

- **What is on `main` already runs on players' computers.** Every push there rebuilds the `dev-latest` pre-release, for those who chose the dev build.
- **The mod is never alone.** It shares the game with a modpack's hundred others. What cannot work somewhere is turned off there, and the game goes on.

## How it fits together

```mermaid
flowchart LR
    game(["Minecraft"]) -- hooks --> mixin["mixin/"]
    game -- ticks, keys --> platform["compat/Platform"]
    platform --> client["MistyClient"]
    mixin --> parts["features/, hud/, cosmetics/, social/"]
    client --> parts
    config[("MistyConfig")] <--> parts
    config <--> screens["ui/, menu/"]
    launcher[["Mistly Launcher"]] <-- client.json --> link["config/LauncherLink"]
    link --> config
    site[["mistly.cc"]] <-- its own threads --> net["net/"]
    net --> parts
    net --> screens
    screens -- texts, values, mouse --> view["shared/: view/"]
    view --> canvas["shared/: draw/Canvas"]
    canvas --> painter["compat/Painter"]
    painter -- a few draw calls --> game
```

- **The game and the loader are reached through `compat/`.** `Platform` is the only class that may call Fabric or Forge, `Versions` holds what changed between two Minecraft versions.
- **Settings are one object**, `MistyConfig`, the same in every version and modpack: `shared/`'s `SharedSettings` writes them, and the presets, in `client-settings` of the launcher's folder, over what is there (a setting this version does not know stays), and a copy in the game's `config/misty-client.json`, used without the launcher. Screens change it at once, and the change shows at once; it is saved when the screen closes. Loading a preset replaces the whole object: always read `MistyClient.config()` again, never keep a reference to it or to a module's state.
- **The interface is drawn by our own code**, not by the game's widgets: a screen of the game (`ui/ViewScreen`) gives texts, values and actions to a view of `shared/`, which draws itself on a `Canvas`. The view knows nothing of Minecraft, so the same screen works in every version.
- **The network has its own threads.** The rest of the mod reads the last known state from memory, and never waits.

## Where things are

| Path | What it holds |
|---|---|
| `src/main/java/online/mistylauncher/client/` | The mod, one source for 1.16.5 to 26.4.1 and for Forge 1.20.1 |
| `compat/` | The loader, the differences between versions, the drawing (`Painter`, `Quads`) |
| `config/` | Settings, presets, the link with the launcher |
| `net/` | Mistly network: who is online with Mistly, friends, conversations |
| `hud/` | The HUD modules, where they sit, the editor |
| `features/` | Everything one turns on: zoom, clips, crosshair, emotes, auto GG… |
| `cosmetics/`, `social/`, `achievements/` | Capes, wings, hats, Minime; the badge in the player list and the chat; the achievements |
| `menu/`, `ui/` | Loading, main menu, background; the grid and every other screen |
| `mixin/` | Hooks into the game, listed in `misty-client.mixins.json` |
| `shared/` | The interface: `draw/` (engine), `view/` (screens), its font and pictures, and the logic every version shares (`keys/`, `pvp/`). Plain Java 8, no Minecraft |
| `art/` | What the pictures are made from, and the scripts that make them |
| `legacy/` | 1.14.4 and 1.15.2 (Fabric), 1.12.2, 1.8.9 and 1.7.10 (Forge): own sources (the screens come from `shared/`), own Gradle, root version and licence |
| `rust/audio/` | `mistly-audio.exe`, the sound of the clips on Windows, put in the Fabric jars |
| `rust/horizon/` | Mistly Client for Horizon |

The launcher has this repository as a submodule (`misty-client/`), for its tests only. It also draws `textures/cape/misty.png`, `early.png` and `team/frame_*.png`: change one of them, and say that the launcher must follow.

## Commands

JDK 25.

```bash
./gradlew :26.3:runClient      # the game with the mod, in one version
./gradlew :1.20.1:compileJava  # one version, in a few seconds
./gradlew build                # every version: build/libs/misty-client-<version>+mc<minecraft>.jar
node .github/scripts/check-lang.js          # every text in every language
cd legacy/forge-1.8.9 && ./gradlew build    # a legacy version, on its own (JDK 21 for the Forge ones)
```

Always name the version of `runClient`: without it, Gradle starts the game in all fourteen. The Forge jar goes in `versions/1.20.1-forge/build/libs/`. The launcher reads the version from the names of the jars.

To go straight to what you are working on, give the game a property: `JAVA_TOOL_OPTIONS=-Dmisty.debug.open=grid ./gradlew :26.3:runClient`.

- `misty.debug.open`: the screen to open at start, `grid`, `grid:<module>`, `wardrobe`, `mods` or `editor` (not in 1.16.5, whose first menu is opened another way)
- `misty.debug.emote=<id>`: an emote played in a loop
- `misty.api=<url>`: another site than mistly.cc
- `misty.lyrics=<url>`: another site than lrclib.net for the Lyrics module. It follows `music.json`, in the folder of `misty.launcher.dir`

## One source, many versions

The sources are written for 26.3 (`vcsVersion`). [Stonecutter](https://stonecutter.kikugie.dev) makes the others from them.

- **A name that changed** goes in `stonecutter.gradle.kts` (`renomme`, `remplace`, and `avance` for 26.4). **Code that changed** goes in a condition, `//? if >=1.21.6 {`, in `compat/` when more than one place needs it. Never copy a file for a version.
- Inactive code sits in `/* */`, and a condition inside it in `/^ ^/`. There is no third level.
- Never make a version older than 26.1 the active one: the renames go one way, and would be written into the sources.
- The renames read text, not Java, so they only know the shapes already in use. Copy a signature from a neighbour (`final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {`, on one line) rather than writing your own.
- Before 1.20 the game draws with a `PoseStack`. Only the methods named `extractRenderState`, `extractWidgetRenderState`, `extractContents` or `misty$…` are converted, and only if their first parameter is the imported `GuiGraphicsExtractor`. Any other compiles, then crashes the game when it starts.
- Up to 1.20.4 the code is compiled as Java 17, up to 1.21.11 as Java 21: no newer syntax outside a condition.
- Settings of a version: `stonecutter.properties.toml`. `mod.mc_releases` lists the Minecraft versions the launcher starts with this jar (`.github/scripts/manifest.py` writes it in `misty-client.json`), `mod.loader_min` stays as low as possible (modpacks pin their loader).

**Hooks.** A mixin whose target is missing is skipped, never fatal (`defaultRequire: 0`), so a wrong one says nothing: `runClient` applies them all at start and writes in the log those that found nothing. Read it. A mixin of the list that has no class is fatal: the game does not start. When a whole class is inside a `//? if`, give its `else` an empty one, as `ItemMixin` does (`./gradlew build` checks it). Give the target of an `@At` its whole signature (`…;blitSprite(Lnet/minecraft/resources/Identifier;IIII)V`): up to 1.21.11 the build translates the names for the players' jar and leaves a short one alone, which then works with `runClient` but finds nothing in their game (the build says `is not fully qualified`). What a mixin adds to a class of the game starts with `misty$`.

**What the game does with our failures.** A `try` is not always enough: when a post effect does not load, the game catches it itself, takes all the player's resource packs off, or leaves the world for the title screen. Ask for one the way `MotionBlur` does (`ShaderManagerMixin`).

**Forge 1.20.1** is built from the same sources by `build.forge.gradle.kts`, with `//? if forge`. It draws the HUD itself, so what a mixin does there on Fabric goes through its events (`Platform.forge`). Its Mixin is older (0.8.5): it cannot target an interface, and refuses at compile time a target that does not exist.

## Fluidity

Players install a client for its frame rate. A feature that costs frames is a bug, even when it works.

- **Off means free.** A hook looks at its setting first, and does nothing more when it is off, hidden or out of a world. No thread, no timer and no texture before the first use.
- **Nothing slow on the render thread.** Network, files, archives, picture making: on a worker, then back with `Minecraft.getInstance().execute(…)`. The state of the game is read and changed on the render thread only. While the game starts, use `Canvas.ahead`, never a thread of your own: before Minecraft 26, a thread that ends while the game loads LWJGL stops the game at once, without a crash report.
- **Who one is comes from `MistyPlayers`**, which keeps it: up to 1.15.2 the game makes the id again from its text, with a regular expression, at each call, and it is asked for each player seen. Forge 1.8.9 and 1.12.2 call `renderPlayerList` in every frame, even without Tab.
- **Once a frame, not once a call.** A HUD module is asked for its place, its size and its drawing in the same frame: keep the result for `HudManager.frame()`, as `TextModule` does. What moves slowly is read less often (the scoreboard, 20 times a second at most).
- **A frame creates as little as it can.** `Type`s are constants, a text is built again only when its value changes (`Preview.said`), an identifier is made once and never while drawing.
- **Few draw calls.** `Canvas` sends together what follows in the same texture. Draw all the backgrounds, then the pictures, then the texts; alternating them costs a call each time.
- **Opening a screen again is instant.** Its view is static and keeps its pictures, made on another thread at their exact size. The editor and the grid open in the middle of a game: they are drawn once under the loading screen (`HudEditorScreen.warm`, `GridScreen.warm`), so that their first opening is instant too.
- **Movement follows time**, never frames: `Ease`, with the seconds since the last frame. The player can turn it all off, and choose the size, the corners and the colour (`Look`): what moves by itself asks `Ease.still`, and what is on takes `Look.top()` and `Look.bottom()`, never a blue of its own.
- **Measure, don't guess.** Same world, same place, nothing else running, before and after: the median, the slowest 5 % and the longest frame. Give the numbers in the pull request. In a world, a frame over 200 ms is written in the log with where the game was stuck (`Stutters`): look for it after a test.

## The interface

- **Style:** black, white and greys, as on Mist ID; the only colour is the night blue behind what is on (and of the squares of the editor's grid that are lit). Geist, sentence case, no all-caps labels, no pixel font. The night landscape of the classic menu, in big squares, is the picture of the launcher and of the website: a background, not a style for what is over it. The logo is flat and white (`Canvas.mark`), never in 3D: the clouds of `Clouds` are only the sea of the modern menu and of the wardrobe. The colours are the constants of `View`: use them, don't add greys.
- `shared/` is compiled for Java 8, also by the legacy versions: no `var`, no records, no `List.of`, nothing of Minecraft. What a view needs from the game goes through a small interface that the screen fills.
- Lengths are the pixels of a 1920 × 1080 window. `place` puts something on whole pixels; `move`, `zoom` and `fade` are for animations and end at rest, or the text stays blurred.
- What answers the mouse is a `Spot`. The screen lays an invisible widget of the game on it (`Spots`), and that is what gives Tab, the narrator and the click sound (up to 1.12.2, `Spots` handles the keys and the sound itself). What is scrolled out of sight has `shown = false`. The second click of a double one is dropped when it falls on something else than the first (`Spot.takes`): the first one opened what is there now.
- Other mods act on these screens too. RRLS shows the main menu while the game still loads, so what needs the game's models waits for them (`PlayerFigure.ready`), and it hides the later loadings by giving them a surface that draws nothing (`Versions.blank`). Controlify looks for the buttons of the title screen by their name in the game, and crashes without them: `Spot.said` holds that name.
- There are two main menus, `MenuView` and `ClassicView` (the `classicMenu` setting, on by default, saved as `classicMainMenu` so that the files that said no by default get it too), and `MistyTitle` fills both: what one adds to the first needs its place in the second, and the button that goes to the other stays at the same place in both: a click too many must not land on "Quit". The classic one keeps the order of the game's own menu, one button under the other. It, and the game's menus opened from it, are over `Landscape`: four ridges, the mist and the stars, made of plain rectangles in one draw call, as fast as the game's panorama option says.
- The loading (`LoadingView`) is over the same `Landscape`. Its memory and processor are read by `Vitals`, on the pictures' thread: the processor is worked out from the time the game has used, because Java's own figure goes through the performance counters of Windows, which can block for seconds.
- The Chat module moves the game's own chat, it does not draw another: the hooks of `ChatComponentMixin` shift the drawing and the mouse together, or the links of the messages are no longer under it. What one selects is in `ChatSelection`, which reads the lines through `ChatLog`. A press on a player's name makes the game write `/msg`: when it becomes a selection, what one was writing is put back.
- The modules have two menus, chosen by the player (`sideMenu`, off by default): the grid, and a panel on one side. Both are the same `GridView`, with the same tiles, pages and presets; with `side`, `SideView` lays them out as a list and a card. So a module or an option added once is in both. In a world the panel leaves the game sharp (`GridScreen.clear`), and it asks `Hud.find` where the chosen module is, to frame it and to go to the other side when it would hide it. With it on, Right Shift opens the panel, and its "Move" the editor.
- The editor of the HUD (`EditorView`, its grid in `Lattice`, what attracts a module in `Magnet`) is drawn in two times: `under`, the grid, then the modules by the game, then `draw`, the frames, the dock and the tray. The dock goes up by itself when a module is behind it, and leaves while one moves something. It only knows boxes, in the game's pixels: the screen says where they are (`find`) and puts them elsewhere (`put`, `place`). Whatever changes them goes between `begin` and `end`, or it cannot be undone. What one holds is moved by the frame, before the game draws the modules, not by the mouse events.
- What Mistly announces goes through `Toasts.show(title, line)`, never the game's `SystemToast`: `ToastView` keeps them in a queue and draws one at a time at the top centre, over every screen (`ToastMixin`).
- The mouse pointer before 1.21.9: what is drawn under the mouse calls `Pointer.ask` in each frame (`compat/Pointer`); from 1.21.9 the game does it
- The icon of the window and of the taskbar is `icon.png`, in six sizes (`AppIcon`), given to the window by `compat/WindowIcon`, with the Mistly menu only: with the game's own menu, the game's icon stays.
- The player can have square corners (`Canvas.square`): `Canvas` draws every shape as a rectangle, a disc too. What rounds a picture by itself asks it first, as `Panel.round` does.
- Two `Picture`s never share a texture number (`Target`).
- The game blurs once a frame, and since 1.21.6 draws one 3D figure a frame: a second one replaces the first (`ViewScreen.hasYou`).
- The game's own buttons, sliders and lists get their look from pictures that `art/widgets.mjs` makes, not from code.
- Everything in `art/` is made by a script. After a change: `node interface.mjs` (font and icons), `node widgets.mjs`, `node clouds.mjs --fine` (from `clouds.bbmodel`, a Blockbench file).

## Adding something

**A HUD module.** A class in `hud/modules/` (extend `TextModule` for one line of text), added to the list of `HudManager`. It draws itself from (0, 0); the manager places it. Its texts are `misty.module.<id>`, and `misty.module.<id>.<setting>` with `.tip` for each switch. `preview()` is its picture on the grid, where it gets its tile without anything else to do. `available()` hides it when it has nothing to show.

**An option.** A public field in `MistyConfig` with its default value (old settings files do not have it), a line in `ui/Tiles`, the texts `misty.option.<key>` and `.tip`, and `misty.tile.<key>` when the name is longer than about 17 letters. If there is more to choose, a page in `ui/Pages`. If it is about the screens and not the game, a preset must not change it: add it to `MistyConfig.keep`.

**A key.** Its default is one that other mods do not use (before 1.21.9 a key shared by two actions works for one only). `ui/KeyBinds` lists those named `key.misty.` in the settings by itself, except in the legacy Forge trees, where it goes in `Keys.ALL`.

**A screen.** A view in `shared/…/view/` that extends `Panel`, then a class that extends `ViewScreen`: `fill()` gives it its texts and actions, `draw()` calls it. An answer that comes later checks that the view still belongs to its screen (`VIEW.owner == this`).

**A text.** Never in the code: a key in the **five** files of `lang/` (en, fr, es, it, ru). `check-lang.js` fails if one misses it.

**An icon.** Its Lucide path in `art/icons.json`, then `node interface.mjs`.

**A new Minecraft version.** `settings.gradle.kts`, `stonecutter.properties.toml`, then `compat/` until it compiles, then a full look in game. The game's shaders change names too (26.4 renamed the one of the motion blur): `./gradlew build` looks for those that `post_effect/` uses, and their names are in `build.gradle.kts` (`fullscreen`).

Every code file starts with the Mistly header: copy it from another one.

## Accounts and network

- The Minecraft token never leaves the game. The mod proves the account as a server does (`joinServer` at Mojang, checked by the site), and only keeps the site's own token.
- Mojang answers 429 when an account proves itself too often, and the player can then no longer join a server. Keep the delays of `MistyNetwork`: 20 s after the start, 30 s after joining a server, then a wait that doubles at each failure. Never retry in a loop.
- What a server sends (the scoreboard, the chat, names) can be anything: a number too long for an `int`, our own `§{…}` marks (`Sidebar`). It is read without ever throwing: on the render thread, that closes the game.
- With `network` off, nothing is sent and nothing is fetched.
- What other players send (names, messages, skins) is checked and cut before it is shown.

## Commits, pull requests, releases

- Only `main` lives. Make a branch, open a pull request to `main`, delete the branch once merged. **Ask a maintainer before** pushing to `main`, merging, deleting a branch or publishing.
- One commit, one change. Subject in English, imperative, no final period, about 72 characters, saying what it does for the player: `Add a Combo HUD module that counts landed hits`. The body, if any, says why. When Claude wrote the change, end with `Co-Authored-By: Claude <noreply@anthropic.com>`.
- Never commit `build/`, `run/`, `versions/*/build/` or a jar.
- What a player will notice gets a line in `CHANGELOG.md` of this repository, not the launcher's, in the words of a player. It goes under `## Unreleased`, which takes the number of the version at the release.
- Players get it when a **release** is published: `release.yml` builds every version and attaches the jars. Without the right to create one, run the "Publish release" workflow (`publish.yml`) on `main` with the version, which must be the `mod.version` of `stonecutter.properties.toml` and have its section in the changelog; it then waits for a review in the `release` environment.
- Misty License 1.0 (`LICENSE.txt`), the same text in the launcher and the installer, and in every jar as `LICENSE_misty-client.txt`: free to use, modify and share, not to sell. GPL code cannot come in: its licence does not allow that condition.

## Before you say it is done

There are no unit tests: the game is the test.

1. `./gradlew build` and `check-lang.js` pass: CI runs both on every pull request (`ci.yml`), with `rust/audio`. If `shared/` or `legacy/` changed, build the legacy versions too (`legacy.yml`).
2. You ran it in the game and looked at it: in 26.3, and in the oldest version your change touches. For a screen, also in a small window (1280 × 720), with the keyboard alone, and in a world as well as in the menu. For the loading or the main menu, also in a modpack: Fabulously Optimized has RRLS and Controlify.
3. The log has no hook that found nothing and no new error.
4. If it runs each frame, you measured it.
5. You say what you did **not** run. "Compiles, not tested on 1.16.5" helps; silence does not.
