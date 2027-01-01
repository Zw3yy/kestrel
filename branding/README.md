# Kestrel identity

A kestrel can hang in the wind with its head perfectly still. That is the idea of the mod: the world moves, the game stays steady.

**Name:** Kestrel, `kestrel` in code and file names.
**In one line:** One performance mod instead of many.
**Tagline:** Steady in any wind.

## Picture

The head of an American kestrel: slate cap, rust crown, two dark stripes. It is drawn on 32x32 pixels, the size Mod Menu shows.

| File | Use |
| --- | --- |
| `icon-512.png` | Wherever a large icon is needed |
| `../src/main/resources/assets/kestrel/icon.png` | In the game, 128x128 |
| `bird-transparent.png` | On other backgrounds, but not on dark blue or slate |
| `wordmark-dark.png`, `wordmark-light.png` | The name, for light and dark backgrounds |
| `banner.png` | README and link previews |

Enlarge only by whole numbers and without smoothing, so that the pixels stay sharp. Keep the colors, and keep the bird facing right.

## Colors

| Name | Value | Use |
| --- | --- | --- |
| Amber | `#E8A33D` | Background |
| Ink | `#1B1E28` | Text, stripes |
| Cream | `#F6EAD2` | Light text, face |
| Slate | `#4F7190` | Cap, secondary color |
| Rust | `#C4552D` | Accent |

Use ink on amber or cream, and cream or amber on ink. The website is dark, with the bird on an amber panel. Rust and slate are for shapes, not small text.

## Words

Short and plain. Say what a feature does and what it leaves alone. Give numbers only if they were measured, and say where. Name the mods that Kestrel does not replace.

## Changing it

Edit `draw.py` and run `python branding/draw.py` (needs Pillow). It makes every picture again. `gallery.py` makes the pictures for the website in `docs`.
