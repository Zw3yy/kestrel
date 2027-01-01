# Changelog

Versions are numbered `major.minor.patch`: patch for fixes, minor for new features.

## 0.3.0 - 2027-01-01

For Minecraft 26.4.1.

### Added

- New worlds open sooner. The game no longer waits for a save right after loading, the chunks around the spawn point start earlier, and the loading screen closes when the world is ready. In our test with Sodium it took 2.0 seconds instead of 2.7 on an SSD, and 2.3 instead of 3.6 on a hard disk. Saved worlds open about as fast as before. This is left to Ksyxis if it is installed.

## 0.2.0 - 2027-01-01

For Minecraft 26.4.1.

### Added

- Chunks reach you sooner. New terrain no longer waits while saved regions are searched one chunk at a time, and more than 4 chunks can be on their way at once. In our test, the view in new terrain was complete after about 8.5 seconds instead of 14 to 20.
- New terrain is made with less repeated work, and the world is the same. In our test it took 9% less time in the Overworld and 12% less in the Nether.
- Explosions are calculated faster, with the same destroyed blocks, drops and damage.
- Mobs look for paths, beds and workstations with less repeated work, and make the same decisions.
- A settings page, opened from Mod Menu. It needs Mod Menu and Cloth Config, which are both optional, and shows which features are left to another installed mod.
- An icon.

### Changed

- Settings that are new in an update are added to your existing `config/kestrel.properties`.

Terrain and chunk loading are left to C2ME if it is installed, explosions and mob AI to Lithium.

The times were measured on an Intel i5-10400F. Yours will differ.

## 0.1.0 - 2026-12-31

First version, not published.

- Skips drawing mobs, items and block entities hidden behind solid blocks
- Merges nearby XP orbs of equal value
- Limits FPS while the window is not focused
- Draws the HUD and text with less work
- Finds entity collisions faster
- Works out redstone wire power faster
- Uses less memory for block shapes, entity models and loaded chunks
