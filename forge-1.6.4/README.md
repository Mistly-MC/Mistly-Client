# Mistly Client for Forge 1.6.4

Mistly Client for **Minecraft 1.6.4 with Forge** (9.11.1.1345), made from the Forge 1.7.10 version (`../forge-1.7.10`), with its features and look: the Mistly main menu, the game's menus over the Mistly landscape, the settings, the HUD and its editor, zoom, fullbright, PvP, Server, Presets, the wardrobe and the Mistly cosmetics, the Mistly network and the Discord status.

## How it is built

- **Voldeloom** (a Loom for the ancient Forge versions; ForgeGradle 1.0 is gone): the game with the MCP names in development, the release jar remapped to Forge's SRG names (`remapJarForRelease`).
- **Retrolambda**: the sources are Java 8 like the other Forge versions', but Forge 1.6.4 reads classes with ASM 4 (class files up to Java 7, no lambdas): the compiled classes are turned into Java 7 ones. The game runs on Java 8, so Java 8's library stays usable.
- **Mixin 0.7**, shipped in the jar and started by the coremod (`MistlyCoremod`), with its own ASM 5, Guava and Gson moved under `online.mistylauncher.legacy.shadow` (the game's are too old: ASM 4, Guava 14, Gson 2.2) and log4j (1.6.4 has none).
- **The refmap**: the MCP -> SRG mappings are made from Forge's sources (`generateMcpSrg`), Mixin's annotation processor writes the refmap; `reobfMixinShadows` gives the mixins' own `@Shadow` members their SRG names (Mixin 0.7 looks for them as they are) and names the jar like the others: `misty-client-<version>+mc1.6.4.jar`.

## What differs from 1.7.10

- **Accounts**: 1.6.4 has no authlib. The own account comes from the session the launcher gives (`token:<access token>:<id>`). The Mojang join (Mistly network, servers) goes to the current session server, retried after a 429. The other players' ids are found from their names, at Mojang, by batches of ten, kept, and never more than one request every few seconds (`compat/Accounts`).
- **Skins**: the game asks them to Mojang's old skin server, closed since: they come from the players' profiles instead (`compat/Skins`).
- **Motion blur**: 1.6.4 has no post effects; the frame before is drawn over the new one, see-through.
- **Chat**: lines are strings; keys have no categories (they are added to Options > Controls).

## Build

```bash
./gradlew build      # build/libs/misty-client-<version>+mc1.6.4.jar
./gradlew runClient
```

Gradle runs on Java 21 (it downloads the JDKs 11 and 8 it needs).
