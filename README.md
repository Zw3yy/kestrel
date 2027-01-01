# Kestrel

![Kestrel: one performance mod instead of many](branding/banner.png)

One performance mod for Minecraft 26.4.1 (Fabric) instead of many. Works alone, best alongside Sodium.

- Skips drawing mobs, items and block entities hidden behind solid blocks
- Merges nearby XP orbs of equal value
- Limits FPS while the window is not focused
- Draws the HUD and text with less work, and refreshes F3 values 20 times per second
- Finds entity collisions faster, with exactly the same results (left to Lithium if it is installed)
- Works out redstone wire power faster, with the same results and update order (left to Lithium or Alternate Current if installed)
- Less repeated work in mob AI: finding beds and workstations, judging blocks for paths, and choosing what to do. Mobs make the same decisions (left to Lithium if it is installed)
- Calculates explosions faster, with the same destroyed blocks, drops and damage (left to Lithium if it is installed)
- Makes new terrain with less repeated work: surface rules, underground water, biome search and block reads. The generated world is the same (left to C2ME if it is installed)
- Chunks reach the player sooner: new terrain no longer waits while saved regions are searched one chunk at a time, and more than 4 chunks can be on their way at once (left to C2ME if it is installed)
- Opens new worlds sooner: no waiting for a save right after loading, and the first chunks start earlier (left to Ksyxis if it is installed)
- Uses less memory for block shapes, entity models and loaded chunks

**[Website](https://zw3yy.github.io/kestrel/)** · **[Download](https://github.com/Zw3yy/kestrel/releases/latest)** · **[Report a problem](https://github.com/Zw3yy/kestrel/issues)**

## Install

Install [Fabric](https://fabricmc.net/use/installer/) for Minecraft 26.4.1, then put the Kestrel `.jar` in your `mods` folder. Fabric API is not needed. This is an early version, so back up worlds you care about.

## Settings

With [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config](https://modrinth.com/mod/cloth-config) installed, open Mods, choose Kestrel and press the settings button. Both are optional. The page asks for a restart where one is needed, and shows which features are left to another installed mod.

The same settings are in `config/kestrel.properties`. Restart the game after editing the file.

What changed in each version is in the [changelog](CHANGELOG.md).

## Building

`./gradlew build` creates the mod in `build/libs`. `./gradlew runClientGameTest` runs the in-game tests, add `-PwithSodium` to include Sodium, or `-PwithSettingsPage` to test the settings page (`KESTREL_ONLY=settings` tests nothing else).

`./gradlew runGameTest runGameTestFullMemory` checks that game logic is unchanged, without opening a window. It plays eleven scenes (redstone, climbing wires and torches, hoppers, mobs, a village by day and at bedtime, a crowd, boats and odd blocks, TNT and fluids, all kinds of explosions, plants) several times from the same start and compares every entity, block and container on every tick. The `[LOGIC]` fingerprints of both launches must match. To look into a difference, set `KESTREL_SCENE` to one scene and `KESTREL_FULL_DATA=1`, then compare the files in `build/run/*/logic`. More tests compare random collisions, redstone, explosions, paths and searches for beds and workstations with Kestrel on and off. `KESTREL_BENCH=logic` compares speed instead, and `KESTREL_BENCH=logic-profile` shows where the time goes.

`KESTREL_TERRAIN=compare ./gradlew runTerrainTest` generates the same places with Kestrel on and off in all three dimensions and compares every block, biome, height, structure and scheduled water update. `bench-overworld` and `bench-nether` compare speed, and `profile` shows where the time goes. `fly` simulates a player who arrives somewhere new, at normal game speed, and measures how soon the view is complete. With `KESTREL_FLY_RETURN=true` the player also comes back to saved chunks.

`KESTREL_START=5 ./gradlew runStartTest` creates and opens worlds in the normal game with the faster world start on and off, and measures every step. Add `-PstartDir=C:/some/folder` to test another disk, and `KESTREL_START_PROFILE=1` to see where the time goes.

`./gradlew runJoinServer` and `./gradlew runJoinClient`, started together, check joining a real server. `-PserverWithout` and `-PgameWithout` leave Kestrel out on one side. What the server needs is described in `build.gradle`.

## License

MIT, see [LICENSE](LICENSE).
