# What the pictures are made from

Nothing here goes in the jars: these are the originals, and the scripts that turn them into what the game loads. The scripts need [Node.js](https://nodejs.org) 20 or later, nothing else. Run them from this folder.

| Original | Script | What it writes |
|---|---|---|
| `fonts/` (Geist), `icons.json` | `node interface.mjs` | The letters and the icons of the interface: `outlines.bin`, in `shared/src/main/resources/assets/misty/ui/` |
| `clouds.bbmodel` | `node clouds.mjs --fine` (about 20 seconds; without `--fine`, a quick draft) | The bricks of the logo and the sea of clouds, already lit: `clouds.png` and `clouds.bin`, in the same folder |
| `dark_shades.bbmodel` | None: its numbers are in `shared/…/wear/DarkShades.java` | The dark shades of the wardrobe; their texture is `textures/entity/dark_shades.png` in each version. |
| Drawn by the script | `node widgets.mjs` | The game's own buttons, sliders, tabs and lists in black, in `src/main/resources/assets/minecraft/textures/gui/` |

## The clouds

Open `clouds.bbmodel` in [Blockbench](https://www.blockbench.net) (free) to change them. Every brick has its group, the front faces north, and 2 units make a pixel of the logo.

- `logo` and `bars`: the Mistly logo in bricks. The interface no longer draws it: its logo is flat, `Canvas.mark`
- `front`, `left` and `right`: the clouds of the menu, where the character stands
- The animations `loading`, `idle` and `dive` show in Blockbench what the interface does. The game only takes from them the side each brick comes from, in `loading`: the movements themselves are code (`shared/…/draw/Clouds.java`)

A new brick must be named like its neighbours (`front_32`), or `clouds.mjs` leaves it out.

## Licenses

- [Geist](https://vercel.com/font): SIL Open Font License (`fonts/OFL-Geist.txt`)
- [Lucide](https://lucide.dev), for most of the icons: ISC and MIT

Both texts are next to `outlines.bin`, so they are in every jar. The rest is under the [Misty License](../LICENSE.txt), like the mod.
