"""The Hippie Helper's item texture: a wooden quilting hoop on a short handle, stretched with spiral tie-dye. Run from the repo root."""
import math
from PIL import Image

OUT = 'src/main/resources/assets/fourtwenty/textures/item/hippie_helper.png'
RAINBOW = [(230, 57, 70), (247, 140, 40), (250, 214, 60), (90, 200, 90), (60, 150, 230), (150, 90, 210)]
WOOD, WOOD_DARK, WOOD_LIGHT = (176, 122, 70), (110, 72, 40), (214, 166, 110)

img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
px = img.load()
cx, cy, r = 9.5, 6.5, 5.6
for y in range(16):
    for x in range(16):
        dx, dy = x + 0.5 - cx, y + 0.5 - cy
        d = math.hypot(dx, dy)
        if d <= r - 1.2:
            a = (math.atan2(dy, dx) / (2 * math.pi) + d / 6.0) % 1.0
            px[x, y] = RAINBOW[int(a * len(RAINBOW)) % len(RAINBOW)] + (255,)
        elif d <= r:
            px[x, y] = (WOOD_LIGHT if dy < -1 else WOOD_DARK if dy > 2 else WOOD) + (255,)
# the handle, down and left from the hoop
for i, (x, y) in enumerate([(5, 10), (4, 11), (3, 12), (2, 13), (1, 14)]):
    px[x, y] = WOOD + (255,)
    if x + 1 < 16:
        px[x + 1, y] = WOOD_DARK + (255,)
img.save(OUT)
print('wrote', OUT)
