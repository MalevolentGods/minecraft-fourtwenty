#!/usr/bin/env python3
"""Mipmap rescue for other mods' block textures (the user, 2026-11-28).

Minecraft can only mipmap the block atlas as many levels as its least power-of-two-friendly sprite allows. One odd texture in another
mod (Display Delight's 4x7 ctd_pufferfish_roll) drops the whole atlas to mip level 0: every block in the pack shimmers at a distance,
and our 512 px tie-dye worst of all. This copies each such texture out of its mod's jar, scales it up by a whole number with nearest
neighbour (it looks identical; same aspect, so models' UVs still fit) until both sides are multiples of 16, and writes it into Four
Twenty's resources under the other mod's namespace, so it overrides the original when both mods are loaded.

Usage: python tools/fix_foreign_mip_textures.py <mods folder>
Run again when a mod is updated or another offender shows up in the client log ("limits mip level from 4 to N").
"""
import io
import math
import sys
import zipfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets'

# mods whose block and item textures are scanned; every one too small or oddly sized to mipmap is rescued
MODS = ['displaydelight']
MIP = 16   # both sides a multiple of 16 allows mip level 4, the game's default


def scale_for(w, h):
    """The smallest whole scale that makes both sides multiples of MIP."""
    need = lambda n: MIP // math.gcd(n, MIP)
    a, b = need(w), need(h)
    return a * b // math.gcd(a, b)


def main(mods):
    import re
    for prefix in MODS:
        jars = sorted(Path(mods).glob(prefix + '*.jar'))
        if not jars:
            print(f'skip {prefix}: no jar in {mods}')
            continue
        fixed = 0
        with zipfile.ZipFile(jars[-1]) as z:
            names = set(z.namelist())
            for path in sorted(names):
                if not re.match(r'assets/[^/]+/textures/(block|item)/.+\.png$', path) or path + '.mcmeta' in names:
                    continue                      # animated textures are left alone
                img = Image.open(io.BytesIO(z.read(path))).convert('RGBA')
                if img.width % MIP == 0 and img.height % MIP == 0:
                    continue
                k = scale_for(*img.size)
                out = ASSETS / path[len('assets/'):]
                out.parent.mkdir(parents=True, exist_ok=True)
                img.resize((img.width * k, img.height * k), Image.NEAREST).save(out)
                fixed += 1
        print(f'{jars[-1].name}: {fixed} textures rescued')


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else '.')
