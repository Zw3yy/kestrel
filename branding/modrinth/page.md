**One performance mod instead of many.** Kestrel makes Minecraft draw less, repeat less work and load chunks sooner. It runs on its own and works best alongside [Sodium](https://modrinth.com/mod/sodium).

## What it does

**More FPS**
- Skips drawing mobs, items and chests that are fully hidden behind solid blocks
- Draws the HUD, menus and text with less work
- Lowers the FPS while another window is in front

**Chunks sooner**
- New and saved chunks reach you sooner
- New terrain is made with less repeated work, and the world is the same

**Less work for the game**
- Faster mob AI, collisions, redstone wire and explosions
- Merges nearby XP orbs of equal value, and you get the same amount of XP
- Keeps only one copy of identical block shapes and models, to use less memory

## Does it change how the game plays?

It is made not to. Mobs, redstone, explosions and terrain are compared with Kestrel on and off in automatic tests, block by block and tick by tick, and the results have to match.

Three things are different on purpose: XP orbs merge much more often, the FPS drop while the window is in the background, and F3 values refresh 20 times per second. You can turn all of them off.

## Measured

| | Without Kestrel | With Kestrel |
| --- | --- | --- |
| New terrain, until the view is complete | 14 to 20 s | about 8.5 s |
| Time to make Overworld terrain | 2798 ms | 2546 ms (9% less) |
| Time to make Nether terrain | 1434 ms | 1266 ms (12% less) |
| Mobs drawn, 300 of them behind a wall | 302 | 2 |

Measured on an Intel i5-10400F. Your numbers will differ.

## Which mods can it replace?

| Mod | With Kestrel |
| --- | --- |
| EntityCulling, Clumps, Dynamic FPS | Kestrel covers their main job. They have more options |
| ImmediatelyFast, C2ME | Mostly |
| Lithium, FerriteCore, Alternate Current | Partly |
| **Sodium, BadOptimizations, Ksyxis** | **No, keep them** |

You can also keep any of these installed. Where another mod already does the same job, Kestrel leaves that part to it.

## Settings

Install [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config](https://modrinth.com/mod/cloth-config) to get a settings page. Both are optional: the same settings are in `config/kestrel.properties`.

## Good to know

- For Minecraft 26.4.1 with Fabric. Fabric API is not needed.
- In singleplayer you get everything. On a server, the drawing features work from your own game, and the chunk, terrain, mob, redstone and explosion features need Kestrel on the server.
- This is an early version. Back up worlds you care about, and please report anything that behaves differently.
