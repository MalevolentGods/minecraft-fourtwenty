#!/usr/bin/env python3
"""Tie-dyed rugs, couches, beds and shirts, and the Dye Vat (specs/018-tie-dye-shack M2, M3, M5).

The rug, couch and beds draw the plain natural pieces' own models; in game their fabric is re-skinned with the pattern
(client/TieDyeReskin), so here they only borrow the plain blockstates and item models. Shirts get item icons and the
citizen-worn texture, both cut from the pattern masks that tools/generate_tie_dye.py writes (run that first). The Dye Vat
gets its model, a texture for its dye, its recipe and its drop.

Writes under src/main/resources: blockstates, item models, loot tables, tags, the recipe, lang, and
- assets/fourtwenty/textures/item/tie_dye_shirt/<pattern>_<slot>.png (32 px icons, four tinted layers)
- assets/fourtwenty/textures/entity/tie_dye_shirt/<pattern>_<slot>.png (256 px, the 64 x 64 skin layout x 4)
- assets/fourtwenty/textures/block/dye_vat_dye.png

Run again after edits.
"""
import json
import re
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/fourtwenty'
DATA = RES / 'data/fourtwenty'
MASKS = ASSETS / 'textures/block/tie_dye'
PATTERNS = ['crumple', 'stripes', 'bullseye', 'spiral', 'sunburst', 'shibori', 'heart', 'mandala']
SLOTS = 4
WOODS = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped']
DYES = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue',
        'brown', 'green', 'red', 'black']


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')


def loot(block, head_only=False):
    entry = {'type': 'minecraft:item', 'name': f'fourtwenty:{block}', 'functions': [
        {'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['fourtwenty:tie_dye']}]}
    if head_only:
        entry['conditions'] = [{'condition': 'minecraft:block_state_property', 'block': f'fourtwenty:{block}', 'properties': {'part': 'head'}}]
    write_json(DATA / f'loot_table/blocks/{block}.json', {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'entries': [entry], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


def furniture():
    bs = ASSETS / 'blockstates'
    # rug and couch: the natural pieces' blockstates as they are (pattern isn't in their conditions, so every pattern draws them)
    for kind in ('rug', 'couch'):
        (bs / f'tie_dyed_{kind}.json').write_text((bs / f'{kind}_natural.json').read_text(encoding='utf-8'), encoding='utf-8')
        write_json(ASSETS / f'models/item/tie_dyed_{kind}.json', {'parent': f'fourtwenty:item/{kind}_natural'})
        loot(f'tie_dyed_{kind}')
    # beds: every blanket colour draws the white blanket's models (the blanket is re-skinned anyway)
    colour = re.compile(r'(fourtwenty:block/[a-z_]+?_bed)_(' + '|'.join(sorted(DYES, key=len, reverse=True)) + r')(?=["_])')
    for wood in WOODS:
        text = (bs / f'{wood}_bed.json').read_text(encoding='utf-8')
        (bs / f'tie_dyed_{wood}_bed.json').write_text(colour.sub(r'\1_white', text), encoding='utf-8')
        write_json(ASSETS / f'models/item/tie_dyed_{wood}_bed.json', {'parent': f'fourtwenty:item/{wood}_bed_white'})
        loot(f'tie_dyed_{wood}_bed', head_only=True)
    beds = [f'fourtwenty:tie_dyed_{w}_bed' for w in WOODS]
    for tag in ('block/beds', 'item/beds'):
        add_tag(RES / f'data/minecraft/tags/{tag}.json', beds)
    add_tag(RES / 'data/minecraft/tags/block/mineable/axe.json', beds + ['fourtwenty:dye_vat'])


def add_tag(path, values):
    cur = json.loads(path.read_text(encoding='utf-8')) if path.exists() else {'replace': False, 'values': []}
    for v in values:
        if v not in cur['values']:
            cur['values'].append(v)
    write_json(path, cur)


def masks(pattern):
    return [Image.open(MASKS / f'{pattern}_{k}.png').convert('RGBA') for k in range(SLOTS)]


def shirt_shape(px):
    """A T-shirt silhouette, px x px, as an L mask."""
    s = px / 32
    m = Image.new('L', (px, px), 0)
    d = ImageDraw.Draw(m)
    d.polygon([(10 * s, 4 * s), (13 * s, 4 * s), (16 * s, 7 * s), (19 * s, 4 * s), (22 * s, 4 * s), (30 * s, 10 * s), (26 * s, 15 * s),
               (23 * s, 13 * s), (23 * s, 28 * s), (9 * s, 28 * s), (9 * s, 13 * s), (6 * s, 15 * s), (2 * s, 10 * s)], fill=255)
    return m


def shirts():
    icon_dir = ASSETS / 'textures/item/tie_dye_shirt'
    skin_dir = ASSETS / 'textures/entity/tie_dye_shirt'
    icon_dir.mkdir(parents=True, exist_ok=True)
    skin_dir.mkdir(parents=True, exist_ok=True)
    shape = shirt_shape(32)
    outline = shape.copy()
    for p in PATTERNS:
        ms = masks(p)
        for k, m in enumerate(ms):
            # icon: the whole pattern on the shirt, with a darker edge on slot 0's layer for a little shape
            icon = m.resize((32, 32), Image.NEAREST)
            a = Image.composite(icon.split()[3], Image.new('L', (32, 32), 0), shape)
            icon.putalpha(a)
            icon.save(icon_dir / f'{p}_{k}.png')
            skin = shirt_skin(m)
            skin.save(skin_dir / f'{p}_{k}.png')
        write_json(ASSETS / f'models/item/tie_dye_shirt_{p}.json',
                   {'parent': 'minecraft:item/generated', 'textures': {f'layer{k}': f'fourtwenty:item/tie_dye_shirt/{p}_{k}' for k in range(SLOTS)}})
    write_json(ASSETS / 'models/item/tie_dye_shirt.json', {
        'parent': f'fourtwenty:item/tie_dye_shirt_{PATTERNS[0]}',
        'overrides': [{'predicate': {'fourtwenty:pattern': i / 8}, 'model': f'fourtwenty:item/tie_dye_shirt_{p}'}
                      for i, p in enumerate(PATTERNS) if i > 0]})


# The 64 x 64 skin's shirt parts (x, y, w, h), drawn at 4 px a skin pixel.
SCALE = 4
TORSO_FRONT, TORSO_BACK = (20, 20, 8, 12), (32, 20, 8, 12)
TORSO_REST = [(16, 16, 24, 4), (16, 20, 4, 12), (28, 20, 4, 12)]          # top/bottom, sides
ARMS = [(40, 16, 16, 16), (32, 48, 16, 16)]                                # right arm, left arm (every face)


def shirt_skin(mask):
    """One slot of a shirt on the citizen's skin layout: the whole pattern centred on the chest and on the back, and the rest of the shirt
    in a tiling of it, so all four slots cover the shirt's every pixel exactly once."""
    canvas = Image.new('RGBA', (64 * SCALE, 64 * SCALE), (0, 0, 0, 0))
    tile = mask.resize((32 * SCALE, 32 * SCALE), Image.NEAREST)
    fill = Image.new('RGBA', canvas.size)
    for y in range(0, canvas.size[1], tile.size[1]):
        for x in range(0, canvas.size[0], tile.size[0]):
            fill.paste(tile, (x, y))

    def put(src, box):
        x, y, w, h = (v * SCALE for v in box)
        canvas.paste(src.crop((x, y, x + w, y + h)) if src is fill else src, (x, y))

    for box in TORSO_REST + ARMS:
        put(fill, box)
    for box in (TORSO_FRONT, TORSO_BACK):
        x, y, w, h = (v * SCALE for v in box)
        big = mask.resize((h, h), Image.NEAREST)                    # the whole pattern, as tall as the torso
        canvas.paste(big.crop(((h - w) // 2, 0, (h - w) // 2 + w, h)), (x, y))
    return canvas


def dye_vat():
    # the dye: a swirl of the Spiral pattern in four bright colours
    ms = [m.resize((32, 32), Image.NEAREST) for m in masks('spiral')]
    colours = [(214, 52, 120), (245, 196, 42), (52, 178, 120), (60, 110, 214)]
    dye = Image.new('RGBA', (32, 32), (0, 0, 0, 255))
    for m, c in zip(ms, colours):
        g = m.split()[0]
        layer = Image.merge('RGB', [g.point(lambda v, c=ch: v * c // 255) for ch in c]).convert('RGBA')
        dye.paste(layer, (0, 0), m.split()[3])
    dye.putalpha(255)
    dye.save(ASSETS / 'textures/block/dye_vat_dye.png')
    wood, top = 'minecraft:block/stripped_spruce_log', 'minecraft:block/stripped_spruce_log_top'
    hoop = 'minecraft:block/iron_block'

    def box(f, t, tex, faces=('north', 'south', 'east', 'west', 'up', 'down')):
        return {'from': f, 'to': t, 'faces': {d: {'texture': tex} for d in faces}}
    elements = [
        box([1, 0, 1], [15, 2, 15], '#wood'),
        box([1, 2, 1], [2, 12, 15], '#wood'), box([14, 2, 1], [15, 12, 15], '#wood'),
        box([2, 2, 1], [14, 12, 2], '#wood'), box([2, 2, 14], [14, 12, 15], '#wood'),
        box([0.8, 4, 0.8], [15.2, 5, 15.2], '#hoop', ('north', 'south', 'east', 'west')),
        box([0.8, 9, 0.8], [15.2, 10, 15.2], '#hoop', ('north', 'south', 'east', 'west')),
        box([2, 2, 2], [14, 10, 14], '#dye', ('up',)),
    ]
    write_json(ASSETS / 'models/block/dye_vat.json', {'parent': 'minecraft:block/block', 'textures': {
        'wood': wood, 'hoop': hoop, 'dye': 'fourtwenty:block/dye_vat_dye', 'particle': wood}, 'elements': elements})
    write_json(ASSETS / 'blockstates/dye_vat.json', {'variants': {'': {'model': 'fourtwenty:block/dye_vat'}}})
    write_json(ASSETS / 'models/item/dye_vat.json', {'parent': 'fourtwenty:block/dye_vat'})
    write_json(DATA / 'loot_table/blocks/dye_vat.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': 'fourtwenty:dye_vat'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    write_json(DATA / 'recipe/dye_vat.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc',
                                              'pattern': ['P P', 'PCP', 'PPP'],
                                              'key': {'P': {'tag': 'minecraft:planks'}, 'C': {'item': 'minecraft:cauldron'}},
                                              'result': {'id': 'fourtwenty:dye_vat', 'count': 1}})


def lang():
    path = ASSETS / 'lang/en_us.json'
    cur = json.loads(path.read_text(encoding='utf-8'))
    names = {w: ' '.join(x.capitalize() for x in w.split('_')) for w in WOODS}
    entries = {
        'block.fourtwenty.tie_dyed_rug': 'Tie-Dyed Rug',
        'block.fourtwenty.tie_dyed_couch': 'Tie-Dyed Couch',
        'item.fourtwenty.tie_dye_shirt': 'Tie-Dye Shirt',
        'block.fourtwenty.dye_vat': 'Dye Vat',
        'tiedye.fourtwenty.vat.piece': 'Plain piece',
        'tiedye.fourtwenty.vat.vials': 'Vials, one per colour',
        'tiedye.fourtwenty.shirt.how': 'Give it to a colonist of yours: right-click them with it',
        'tiedye.fourtwenty.shirt.given': '%s is wearing it now',
        'tiedye.fourtwenty.shirt.taken': 'You took back %s\'s shirt',
        'tiedye.fourtwenty.shirt.not_yours': 'Only their own colony can dress them',
        'tiedye.fourtwenty.kind.helper': 'Hippie Helper',
        'tiedye.fourtwenty.orders.bed_wood': '%s',
    }
    for w in WOODS:
        entries[f'block.fourtwenty.tie_dyed_{w}_bed'] = f'Tie-Dyed {names[w]} Bed'
    cur.update(entries)
    path.write_text('{\n' + ',\n'.join(f'  {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}' for k, v in cur.items()) + '\n}\n',
                    encoding='utf-8')


def main():
    furniture()
    shirts()
    dye_vat()
    lang()
    print('wrote the tie-dyed rug, couch, 10 beds, shirts and the Dye Vat')


if __name__ == '__main__':
    main()
