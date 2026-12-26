# Mistly Client for Fabric 1.14.4 and 1.15.2

Mistly Client for **Minecraft 1.14.4 and 1.15.2 with Fabric** (the official Fabric Loader and Fabric API). Before 1.16 the game drew its screens without a pose stack, held widget texts as strings and coloured text with the 16 chat colours only, and 1.14 drew its entities straight with GL: the main project's sources (written for 26.3, down to 1.16.5) can't reach these versions, so these two have their own sources, made from the 1.16.5 ones.

- One source for both versions with **Stonecutter**, written for 1.15.2 (`vcsVersion`); 1.14.4 is made from it (`stonecutter.gradle.kts`: `PoseStack` and `RenderSystem` become the mod's GL shims in `compat/`)
- The screens (loading, main menu, grid of modules, wardrobe…) are the ones of every version: `../../shared`, drawn by `compat/Painter.java`
- `compat/GuiGraphics.java` and `compat/Texts.java` bridge the drawing and the text of the rest of the mod
- Like 1.16.5, the jars need Java 17 (Mojang starts these versions with Java 8): they are listed in `newer_java` of `misty-client.json`
- The version of the releases is the main project's (`mod.version` of `../../stonecutter.properties.toml`)

What differs from the other versions:

- The Mistly cloud in the player list and the chat is the font's ☁ (no fonts of its own in a style before 1.16), and RGB colours of texts become the nearest chat colour
- 1.14.4: no Misty hat, item physics, TNT countdown, low fire, short swords, hitbox colour, cloud above the heads nor mini-map (its entities and textures are drawn differently)

## Build

```bash
./gradlew build      # versions/<minecraft>/build/libs/misty-client-<version>+mc<minecraft>.jar
./gradlew :1.15.2:runClient
```
