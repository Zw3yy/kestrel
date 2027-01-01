"""Draws the Kestrel icon. Everything else is made from this one 32x32 picture."""
from pathlib import Path

from PIL import Image

AMBER = '#E8A33D'
COLORS = {
    'k': '#1B1E28', 's': '#4F7190', 'd': '#38536E', 'l': '#7397B3', 'r': '#C4552D', 'R': '#9A3D22',
    'w': '#F6EAD2', 'c': '#DDC6A0', 'y': '#F5B93C', 'o': '#FFFFFF',
}
BIRD = '''
................................
................................
...........llllllll.............
.........lllrrrrrrlss...........
.......llrrrrrrrrrrsss..........
......llrrrrrrrrrrrssss.........
.....llrrrrrrrrrrrssssss........
....llsrrrrrrrrrssssssss........
....lsssrrrrrssssssssssss.......
...lssssssssssddddddddddss......
...lsssssssssssykkkkkksssdd.....
...lsssssssssssykkkookswyydd....
...lssssssssssswykkookwwyyydd...
...lssskkksswwwwykkkkwwwwydddd..
...lssskkkkwwwwwwkkkwwwwwwdddd..
...dsskkkkkwwwwwwkkkwwwwwwkkkd..
...dsskkkkkwwwwwkkkkwwwwww..dd..
...dsskkkkkwwwwwkkkkwwwww.......
...dsskkkkwwwwwwkkkwwwwww.......
...dsskkkkwwwwwwkkkwwwww........
...dsskkkkwwwwwwkkkwwwww........
...dsskkkwwwwwwwkkwwwww.........
...dsskkkwwwwwwwkkwwwww.........
...ddsskkwwwwwwwkwwwwww.........
...Rddskkwwwwwwwwwwwwwww........
..RRRddskwwwwwwwwwwwwwww........
..RrrRddscwwwwwwwwwwwwwwc.......
.RRrrrRdcccwwwwwwwwwwwwwcc......
.RrrkrrRccccwwkwwwwkwwwwcc......
RRrrrrrrRccccwwwwwwwwwwwccc.....
RrrrrrkrrRcccckwwwkwwwkwwcc.....
RrrkrrrrrrRcccccwwwwwwwwccc.....
'''.split()


def bird(background=None):
    assert len(BIRD) == 32 and all(len(row) == 32 for row in BIRD), [(i, len(r)) for i, r in enumerate(BIRD) if len(r) != 32]
    image = Image.new('RGBA', (32, 32), background or (0, 0, 0, 0))
    for y, row in enumerate(BIRD):
        for x, key in enumerate(row):
            if key != '.':
                image.paste(COLORS[key], (x, y, x + 1, y + 1))
    return image


LETTERS = {
    'A': '01110 10001 10001 11111 10001 10001 10001', 'B': '11110 10001 10001 11110 10001 10001 11110', 'C': '01111 10000 10000 10000 10000 10000 01111',
    'D': '11110 10001 10001 10001 10001 10001 11110', 'E': '11111 10000 10000 11110 10000 10000 11111',
    'F': '11111 10000 10000 11110 10000 10000 10000', 'H': '10001 10001 10001 11111 10001 10001 10001', 'I': '111 010 010 010 010 010 111',
    'K': '10001 10010 10100 11000 10100 10010 10001', 'L': '10000 10000 10000 10000 10000 10000 11111',
    'M': '10001 11011 10101 10101 10001 10001 10001', 'N': '10001 11001 10101 10011 10001 10001 10001',
    'O': '01110 10001 10001 10001 10001 10001 01110', 'P': '11110 10001 10001 11110 10000 10000 10000',
    'R': '11110 10001 10001 11110 10100 10010 10001', 'S': '01111 10000 10000 01110 00001 00001 11110',
    'T': '11111 00100 00100 00100 00100 00100 00100', 'V': '10001 10001 10001 10001 10001 01010 00100', 'Y': '10001 10001 01010 00100 00100 00100 00100',
    ' ': '000 000 000 000 000 000 000',
}


def text(words, color):
    """One pixel per dot."""
    image = Image.new('RGBA', (sum(len(LETTERS[c].split()[0]) + 1 for c in words) - 1, 7), (0, 0, 0, 0))
    x = 0
    for c in words:
        rows = LETTERS[c].split()
        for y, row in enumerate(rows):
            for dx, dot in enumerate(row):
                if dot == '1':
                    image.paste(color, (x + dx, y, x + dx + 1, y + 1))
        x += len(rows[0]) + 1
    return image


def scaled(image, times):
    return image.resize((image.width * times, image.height * times), Image.Resampling.NEAREST)


def banner():
    image = Image.new('RGBA', (1280, 640), AMBER)
    picture = scaled(bird(), 18)
    image.alpha_composite(picture, (0, 640 - picture.height))
    for words, size, y in (('KESTREL', 15, 220), ('ONE PERFORMANCE MOD', 5, 370), ('INSTEAD OF MANY', 5, 420)):
        image.alpha_composite(scaled(text(words, COLORS['k']), size), (610, y))
    return image


if __name__ == '__main__':
    here = Path(__file__).parent
    icon = bird(AMBER).convert('RGB')
    scaled(icon, 4).save(here.parent / 'src/main/resources/assets/kestrel/icon.png', optimize=True)
    scaled(icon, 16).save(here / 'icon-512.png', optimize=True)
    scaled(bird(), 16).save(here / 'bird-transparent.png', optimize=True)
    scaled(text('KESTREL', COLORS['k']), 16).save(here / 'wordmark-dark.png', optimize=True)
    scaled(text('KESTREL', COLORS['w']), 16).save(here / 'wordmark-light.png', optimize=True)
    banner().convert('RGB').save(here / 'banner.png', optimize=True)
