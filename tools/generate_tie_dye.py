#!/usr/bin/env python3
"""Tie-dye art (specs/018-tie-dye-shack research R1, R3): the 8 patterns as four greyscale slot masks each, and the models that layer
them. Every pixel belongs to exactly one slot; the masks are white-ish fabric with soft shading, tinted in game by the colourway's colour
for that slot (tint index = slot), so 8 patterns cover all 16 colourways. Slot edges are dithered so they read as dye bleeding.

Patterns are drawn at 32 px per block, for squares of 1 to 5 blocks (specs/018-tie-dye-shack R11): one image per pattern, resampled
to 32N px for an N x N square. A pattern with art in tools/tie_dye_art/<pattern>.png (exactly four flat colours: red, green, blue,
yellow; see the prompts in the spec's research) is cut from that image; the others are drawn from the fields below.

Writes, under src/main/resources:
- assets/fourtwenty/textures/block/tie_dye/<pattern>_<n>_<slot>.png (32n x 32n, n = 1-5)
- the tie-dyed hemp block: blockstate (pattern 0-7), a model per pattern (4 cutout layers), the item model (overrides on
  fourtwenty:pattern), the loot table (copying the look from the block entity), the name
- a preview sheet of every pattern in every colourway: build/tie_dye_preview.png

Run again after edits.
"""
import json
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/fourtwenty'
TEX = ASSETS / 'textures/block/tie_dye'
PATTERNS = ['crumple', 'stripes', 'bullseye', 'spiral', 'sunburst', 'shibori', 'heart', 'mandala']
SLOTS = 4
SIZE = 512         # px of each pattern; one picture per slot serves every square size (a 5x5 slices it ~100 px a block)
ART = ROOT / 'tools/tie_dye_art'
KEYS = [(255, 0, 0), (0, 255, 0), (0, 0, 255), (255, 255, 0)]


def noise(x, y, seed):
    """Deterministic value noise in [0, 1)."""
    n = (x * 374761393 + y * 668265263 + seed * 982451653) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65536.0


def smooth(x, y, scale, seed):
    """Smooth noise: bilinear value noise on a grid of {scale} pixels."""
    gx, gy = x / scale, y / scale
    x0, y0 = math.floor(gx), math.floor(gy)
    fx, fy = gx - x0, gy - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = noise(x0, y0, seed), noise(x0 + 1, y0, seed)
    c, d = noise(x0, y0 + 1, seed), noise(x0 + 1, y0 + 1, seed)
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy


def field(pattern, x, y, size):
    """A cyclic value whose quarter-bands are the slots: what makes each pattern look like itself."""
    c = (size - 1) / 2
    dx, dy = (x - c) / size, (y - c) / size
    r = math.hypot(dx, dy)
    a = math.atan2(dy, dx)
    wobble = smooth(x, y, size / 4, 7) - 0.5
    if pattern == 'crumple':
        # warped blotches: sample smooth noise at a position pushed around by more noise
        wx = x + (smooth(x, y, size / 3, 21) - 0.5) * size * 0.5
        wy = y + (smooth(x, y, size / 3, 22) - 0.5) * size * 0.5
        return smooth(wx, wy, size / 2.6, 11) * 2.0 + smooth(wx, wy, size / 5.5, 3) * 0.5
    if pattern == 'stripes':
        return (x + y) / size * 1.5 + wobble * 0.35
    if pattern == 'bullseye':
        return r * 4.2 + wobble * 0.3
    if pattern == 'spiral':
        return a / (2 * math.pi) * 2 + r * 3.0 + wobble * 0.15
    if pattern == 'sunburst':
        # 8 rays from the middle, alternating, with a core: slot = ray parity + 2 x (outside the core)
        ray = int(((a + math.pi) / (2 * math.pi) * 8 + r * 1.5) % 2)
        return (ray + (2 if r > 0.2 else 0)) / 4 + 0.125
    if pattern == 'shibori':
        # folded diamonds in a 2x2 grid of tiles: rings by diamond distance, offset on alternate tiles
        t = size / 2
        u, v = (x % t - (t - 1) / 2) / t, (y % t - (t - 1) / 2) / t
        alt = (int(x // t) + int(y // t)) % 2
        d = abs(u) + abs(v)
        return (int(d * 4) % 2 + 2 * alt) / 4 + 0.125
    if pattern == 'heart':
        # nested hearts: the smallest heart that holds the pixel sets its ring
        def inside(px, py, s):
            hx, hy = px / s, -py / s + 0.3
            return (hx * hx + hy * hy - 1) ** 3 - hx * hx * hy ** 3 < 0
        s = 0.05
        while s < 3 and not inside(dx * 2.4, dy * 2.4, s):
            s += 0.05
        return s * 1.2
    if pattern == 'mandala':
        return r * 3.5 + math.cos(a * 8) * 0.12 + math.cos(a * 4 + r * 9) * 0.08 + wobble * 0.15
    raise ValueError(pattern)


def slots(pattern, size=SIZE, seed=1):
    """The slot of every pixel, with a little noise at the edges (dye bleeding) and fabric shading."""
    grid, shade = [], []
    for y in range(size):
        row, srow = [], []
        for x in range(size):
            jitter = 0.04 if pattern in ('sunburst', 'shibori') else 0.12
            v = field(pattern, x, y, size) + (noise(x, y, seed + 17) - 0.5) * jitter
            q = v * SLOTS
            slot = int(math.floor(q)) % SLOTS
            edge = abs((q % 1) - 0.5) * 2          # 1 mid-band, 0 at a band edge
            fabric = 0.86 + smooth(x, y, 2, seed + 5) * 0.1 + noise(x, y, seed + 9) * 0.04
            srow.append(min(1.0, fabric * (0.9 + 0.1 * edge)))   # dye pools darker at the edges
            row.append(slot)
        grid.append(row)
        shade.append(srow)
    return grid, shade


def from_art(pattern, size):
    """Slots and shade from an image of four flat key colours. Every source pixel is matched to its nearest key first, then each output
    pixel takes the most common key under it (resampling colours first would blend two dyes into a third one's key and leave stray
    speckles), and a pixel unlike all four of its neighbours takes theirs. Shade is the source's brightness within its key."""
    src = Image.open(ART / f'{pattern}.png').convert('RGB')
    w, h = src.size
    sp = src.load()
    keys = [[0] * w for _ in range(h)]
    lights = [[0.0] * w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            c = sp[x, y]
            k = min(range(SLOTS), key=lambda i: sum((a - b) ** 2 for a, b in zip(c, KEYS[i])))
            keys[y][x] = k
            lights[y][x] = sum(c) / max(1, sum(KEYS[k]))
    grid, shade = [], []
    for ty in range(size):
        y0, y1 = ty * h // size, max(ty * h // size + 1, (ty + 1) * h // size)
        row, srow = [], []
        for tx in range(size):
            x0, x1 = tx * w // size, max(tx * w // size + 1, (tx + 1) * w // size)
            votes, light = [0] * SLOTS, [0.0] * SLOTS
            for y in range(y0, y1):
                for x in range(x0, x1):
                    votes[keys[y][x]] += 1
                    light[keys[y][x]] += lights[y][x]
            k = max(range(SLOTS), key=lambda i: votes[i])
            row.append(k)
            srow.append(max(0.7, min(1.0, 0.82 + 0.18 * light[k] / votes[k])))
        grid.append(row)
        shade.append(srow)
    # a lone pixel (all four neighbours another single key) joins them: specks that small read as noise, not dye
    for y in range(size):
        for x in range(size):
            around = {grid[(y + dy) % size][(x + dx) % size] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))}
            if len(around) == 1 and grid[y][x] not in around:
                grid[y][x] = around.pop()
    return grid, shade


def masks(pattern, size=SIZE):
    grid, shade = from_art(pattern, size) if (ART / f'{pattern}.png').exists() else slots(pattern, size)
    # The four layers are drawn in slot order in one plane. Where two slots meet, each layer samples its own sprite, and rounding can
    # leave both transparent for a fragment: a pinhole showing what's behind (the user saw it as a moving sheen). So each slot also
    # covers every pixel of a higher slot that touches it: those pixels are drawn over by the higher layer anyway, so the picture is
    # unchanged, but no edge is ever left uncovered.
    out = []
    for k in range(SLOTS):
        img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
        px = img.load()
        for y in range(size):
            for x in range(size):
                own = grid[y][x] == k
                under = grid[y][x] > k and any(grid[y + dy][x + dx] == k for dx in (-1, 0, 1) for dy in (-1, 0, 1)
                                               if 0 <= x + dx < size and 0 <= y + dy < size)
                if own or under:
                    g = int(255 * shade[y][x])
                    px[x, y] = (g, g, g, 255)
        out.append(img)
    return out


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')


def cube_model(textures):
    """A full block of four coplanar cutout layers, slot k tinted k. Disjoint masks: no z-fighting under cutout."""
    elements = []
    for k in range(SLOTS):
        faces = {d: {'uv': [0, 0, 16, 16], 'texture': f'#s{k}', 'tintindex': k, 'cullface': d}
                 for d in ('down', 'up', 'north', 'south', 'west', 'east')}
        elements.append({'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces})
    tex = {f's{k}': t for k, t in enumerate(textures)}
    tex['particle'] = textures[0]
    # mipmapped, or a 512 px picture shrunk onto a distant block sparkles
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout_mipped', 'textures': tex, 'elements': elements}


def hemp():
    for i, p in enumerate(PATTERNS):
        write_json(ASSETS / f'models/block/tie_dyed_hemp_{p}.json',
                   cube_model([f'fourtwenty:block/tie_dye/{p}_{k}' for k in range(SLOTS)]))
    write_json(ASSETS / 'blockstates/tie_dyed_hemp.json',
               {'variants': {f'pattern={i}': {'model': f'fourtwenty:block/tie_dyed_hemp_{p}'} for i, p in enumerate(PATTERNS)}})
    write_json(ASSETS / 'models/item/tie_dyed_hemp.json', {
        'parent': f'fourtwenty:block/tie_dyed_hemp_{PATTERNS[0]}',
        'overrides': [{'predicate': {'fourtwenty:pattern': i / 8}, 'model': f'fourtwenty:block/tie_dyed_hemp_{p}'}
                      for i, p in enumerate(PATTERNS) if i > 0]})
    write_json(RES / 'data/fourtwenty/loot_table/blocks/tie_dyed_hemp.json', {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'fourtwenty:tie_dyed_hemp', 'functions': [
            {'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['fourtwenty:tie_dye']}]}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


def lang(entries):
    path = ASSETS / 'lang/en_us.json'
    cur = json.loads(path.read_text(encoding='utf-8'))
    cur.update(entries)
    path.write_text('{\n' + ',\n'.join(f'  {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}' for k, v in cur.items()) + '\n}\n',
                    encoding='utf-8')


def preview():
    """Every pattern (rows) in every colourway (columns), each shrunk to 96 px, for looking at."""
    data = json.loads((RES / 'data/fourtwenty/tie_dye/colourways.json').read_text(encoding='utf-8'))['colourways']
    pal = palette()
    tile_px, gap = 96, 4
    sheet = Image.new('RGB', (len(data) * (tile_px + gap) + gap, len(PATTERNS) * (tile_px + gap) + gap), (40, 34, 30))
    for row, p in enumerate(PATTERNS):
        ms = [Image.open(TEX / f'{p}_{k}.png').convert('RGBA').resize((tile_px, tile_px), Image.NEAREST) for k in range(SLOTS)]
        for col, cw in enumerate(data):
            tile = Image.new('RGB', (tile_px, tile_px))
            for k, m in enumerate(ms):
                rgb = pal.get(cw['colours'][k % len(cw['colours'])], (200, 185, 143))
                g = m.split()[0]
                layer = Image.merge('RGB', [g.point(lambda v, c=c: v * c // 255) for c in rgb])
                tile.paste(layer, (0, 0), m.split()[3])
            sheet.paste(tile, (gap + col * (tile_px + gap), gap + row * (tile_px + gap)))
    out = ROOT / 'build/tie_dye_preview.png'
    out.parent.mkdir(exist_ok=True)
    sheet.save(out)
    return out


def palette():
    """Colour code -> RGB, from tools/terpenes.json (the hemp colours and the Minecraft colours, as the game's palette)."""
    d = json.loads((ROOT / 'tools/terpenes.json').read_text(encoding='utf-8'))
    out = {}
    for c in d['colors'] + d['minecraft']:
        h = c['hex'].lstrip('#')
        out[c['code']] = tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
    return out


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    for old in TEX.glob('*.png'):
        old.unlink()
    for p in PATTERNS:
        for k, img in enumerate(masks(p, SIZE)):
            img.save(TEX / f'{p}_{k}.png')
    # every size in the block atlas, though only the 1x1 is named by a model (the square sizes are picked in code)
    write_json(ASSETS.parent / 'minecraft/atlases/blocks.json',
               {'sources': [{'type': 'directory', 'source': 'block/tie_dye', 'prefix': 'block/tie_dye/'}]})
    hemp()
    lang({'block.fourtwenty.tie_dyed_hemp': 'Tie-Dyed Hemp'})
    print(f'wrote {len(PATTERNS) * SLOTS} masks and the tie-dyed hemp block; preview at {preview().relative_to(ROOT)}')


if __name__ == '__main__':
    main()
