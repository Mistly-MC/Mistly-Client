# Misty Client

Mod Fabric (Java) qui ajoute les fonctionnalités en jeu de Misty : menu, HUD, badge, cosmétiques. Repo : Mistly-MC/Mistly-Client.
Le launcher (Mistly-MC/Mistly-Launcher) le télécharge depuis les **releases GitHub** de ce repo : publier une release lance `.github/workflows/release.yml`, qui compile chaque version et attache les jars et `misty-client.json` (la liste des jars et des versions de Minecraft de chacun) à la release. Le launcher l'inclut aussi comme sous-module `misty-client/`, seulement pour ses tests.

## Compiler

JDK 25.

```bash
./gradlew build      # build/libs/misty-client-<version>+mc<minecraft>.jar, un jar par version de Minecraft
./gradlew runClient  # lancer le jeu avec le mod
```

- Multi-version avec **Stonecutter** : une seule source, écrite pour la version `vcsVersion` (26.3, voir `settings.gradle.kts`). Les versions plus anciennes en sont dérivées (`renomme`/`remplace` dans `stonecutter.gradle.kts`), et la 26.4, plus récente, par `avance`. Le code propre à une version passe par les commentaires conditionnels de Stonecutter, jamais par une copie du fichier.
- Réglages par version : `stonecutter.properties.toml`. `mod.mc_releases` dit sur quelles versions de Minecraft le launcher lance chaque jar (copié dans `misty-client.json` par `.github/scripts/manifest.py`).
- Version du mod : `mod.version` dans `stonecutter.properties.toml`.
- Si une fonctionnalité ne marche pas sur une version, la désactiver pour cette version seulement (voir `compat/`), sans faire planter le jeu.
- **Forge 1.20.1** : les mêmes sources, compilées pour Forge par le projet Stonecutter `1.20.1-forge` (`build.forge.gradle.kts`, ModDevGradle, `META-INF/mods.toml`) : `versions/1.20.1-forge/build/libs/misty-client-forge-<version>+mc1.20.1.jar`. Le code propre au loader passe par `compat/Platform.java` et les conditions `//? if fabric` / `//? if forge` ; ne jamais appeler Fabric ailleurs. Forge dessine le HUD lui-même (pas de `Gui.render`) : ce que les mixins y font sur Fabric passe par les événements de Forge (`Platform.forge`). Le Mixin de Forge (0.8.5) ne peut pas viser une interface, et son processeur d'annotations refuse une cible absente.

## Arborescence

- `src/` : le mod Fabric principal (Stonecutter, 1.16.5 à 26.4.1), aussi compilé pour Forge 1.20.1.
- `legacy/` : les anciennes versions, chacune avec ses sources et son Gradle : `fabric-1.14-1.15/`, `forge-1.12.2/`, `forge-1.8.9/`, `forge-1.7.10/`. Elles lisent la version et la licence à la racine (`../../`).
- `rust/audio/` : `mistly-audio.exe`, le son des clips sous Windows, mis dans les jars Fabric par `build.gradle.kts`.
- `rust/horizon/` : Mistly Client pour Horizon.
- CI : `.github/workflows/ci.yml` compile toutes les versions, vérifie `rust/audio` et les traductions (`.github/scripts/check-lang.js`) à chaque PR ; `legacy.yml` compile `legacy/` seulement quand il change.
- Chaque fichier de code commence par le watermark Mistly (même en-tête que le launcher) : l'ajouter aux nouveaux fichiers.

## Conventions

- Package : `online.mistylauncher.client`, organisé en `config/`, `net/`, `cosmetics/`, `social/`, `hud/`, `menu/`, `ui/`, `features/`, `mixin/`.
- Textes en jeu : clés de traduction dans `src/main/resources/assets/misty/lang/` (en_us, fr_fr, es_es, it_it, ru_ru). Ajouter chaque nouvelle clé dans **tous** ces fichiers.
- `textures/cape/misty.png` et `textures/cape/early.png` sont aussi lus par le launcher, et un test du launcher vérifie qu'elles sont identiques. Si tu les modifies, préviens que le launcher doit être mis à jour.
- Réseau Misty (`net/`) : ne jamais faire sortir le token Minecraft du jeu, et respecter les délais anti-429 (pas de nouvelle tentative en boucle auprès de Mojang).

## Commits et branches

- Branches : seule `main` existe (publiée). Pour un changement : créer une branche temporaire, ouvrir une PR vers `main`, puis supprimer la branche après le merge. Toujours demander avant de pousser sur `main`.
- Message : sujet en anglais à l'impératif, sans point final (`Add a Combo HUD module that counts landed hits`), corps optionnel qui explique pourquoi. Terminer par `Co-Authored-By: Claude <noreply@anthropic.com>` quand Claude a écrit le changement.
- Les joueurs reçoivent un changement quand une **release** est publiée ici (demander avant de publier). Sans pouvoir créer de release (session Claude Code dans le cloud, par exemple) : bouton « Run workflow » du workflow « Publish release » (`.github/workflows/publish.yml`) sur `main`, avec la version (égale à `mod.version`, section `## <version>` dans `CHANGELOG.md`) ; il compile les jars puis attend la validation (« Review deployments ») de l'environnement GitHub `release`, qui doit demander un relecteur. L'entrée du changelog va dans `CHANGELOG.md` de **ce repo** (section `## Unreleased`, renommée au numéro de version à la release), pas dans celui du launcher.
- Licence : Misty License 1.0 (`LICENSE.txt`, la même que le launcher : vente interdite). Elle est copiée dans chaque jar sous le nom `LICENSE_misty-client.txt`.
