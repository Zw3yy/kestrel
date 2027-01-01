"""Puts labels on the pictures from: KESTREL_ONLY=gallery gradlew runClientGameTest -PwithSettingsPage"""
from pathlib import Path

from PIL import Image

from draw import AMBER, COLORS, scaled, text

HERE = Path(__file__).parent
SHOTS = HERE.parent / 'build/run/clientGameTest/screenshots'


def shot(name):
    return Image.open(next(SHOTS.glob(f'*_gallery-{name}.png'))).convert('RGB')


def pair(file, *sides):
    image = Image.new('RGB', (1920, 1080), AMBER)
    for i, (name, label) in enumerate(sides):
        image.paste(shot(name).crop((484, 0, 1436, 980)), (i * 968, 0))
        words = scaled(text(label, COLORS['k']), 7)
        image.paste(words, (i * 968 + (952 - words.width) // 2, 1006), words)
    image.save(HERE / 'modrinth' / file, optimize=True)


shot('settings').save(HERE / 'modrinth/settings.png', optimize=True)
pair('xp-orbs.png', ('orbs-vanilla', 'VANILLA'), ('orbs-kestrel', 'KESTREL'))
pair('hidden-mobs.png', ('wall', 'IN FRONT'), ('behind', 'BEHIND IT'))
