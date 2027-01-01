"""Makes the website's pictures from: KESTREL_ONLY=gallery gradlew runClientGameTest -PwithSettingsPage"""
from pathlib import Path

from PIL import Image

from draw import AMBER, bird, scaled, text, COLORS

ROOT = Path(__file__).parent.parent
SHOTS = ROOT / 'build/run/clientGameTest/screenshots'
DOCS = ROOT / 'docs'

for shot, file in (('wall', 'wall'), ('behind', 'behind-the-wall'), ('orbs-vanilla', 'orbs-vanilla'),
                   ('orbs-kestrel', 'orbs-kestrel'), ('settings', 'settings')):
    image = Image.open(next(SHOTS.glob(f'*_gallery-{shot}.png'))).convert('RGB')
    image.resize((1600, 900), Image.Resampling.LANCZOS).save(DOCS / f'{file}.webp', quality=82, method=6)
scaled(bird(AMBER).convert('RGB'), 2).save(DOCS / 'icon.png', optimize=True)
bird().save(DOCS / 'bird.png', optimize=True)
text('KESTREL', COLORS['k']).save(DOCS / 'wordmark.png', optimize=True)
Image.open(ROOT / 'branding/banner.png').save(DOCS / 'banner.png', optimize=True)
