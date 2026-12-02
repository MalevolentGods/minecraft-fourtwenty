"""Turns the image-gen Hippie Helper art (tools/art/hippie_helper_source.png, a big pixel-art icon on a painted-in checkerboard)
into the item texture: strips the checkerboard by flooding in from the corners, crops, and takes each cell's majority colour."""
import sys
from PIL import Image
from collections import Counter, deque

SRC = 'tools/art/hippie_helper_source.png'
N = int(sys.argv[1]) if len(sys.argv) > 1 else 32
OUT = sys.argv[2] if len(sys.argv) > 2 else 'src/main/resources/assets/fourtwenty/textures/item/hippie_helper.png'

im = Image.open(SRC).convert('RGBA')
W, H = im.size
px = im.load()

def bg(c):
    r, g, b, a = c
    return a < 20 or (max(r, g, b) - min(r, g, b) < 18 and min(r, g, b) > 185)

mask = [[False] * W for _ in range(H)]
q = deque()
for x, y in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
    mask[y][x] = True
    q.append((x, y))
while q:
    x, y = q.popleft()
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        nx, ny = x + dx, y + dy
        if 0 <= nx < W and 0 <= ny < H and not mask[ny][nx] and bg(px[nx, ny]):
            mask[ny][nx] = True
            q.append((nx, ny))
pts = [(x, y) for y in range(H) for x in range(W) if not mask[y][x]]
x0, x1 = min(p[0] for p in pts), max(p[0] for p in pts)
y0, y1 = min(p[1] for p in pts), max(p[1] for p in pts)
side = max(x1 - x0, y1 - y0) + 1
side *= N / (N - 1)  # half a cell of room each side
sx0, sy0 = (x0 + x1) / 2 - side / 2, (y0 + y1) / 2 - side / 2
cell = side / N
out = Image.new('RGBA', (N, N), (0, 0, 0, 0))
op = out.load()
for j in range(N):
    for i in range(N):
        votes, cols, fg, tot = Counter(), {}, 0, 0
        for yy in range(int(sy0 + (j + 0.25) * cell), int(sy0 + (j + 0.75) * cell) + 1):
            for xx in range(int(sx0 + (i + 0.25) * cell), int(sx0 + (i + 0.75) * cell) + 1):
                if not (0 <= xx < W and 0 <= yy < H):
                    continue
                tot += 1
                if mask[yy][xx]:
                    continue
                fg += 1
                c = px[xx, yy][:3]
                k = tuple(v // 32 for v in c)
                votes[k] += 1
                cols.setdefault(k, []).append(c)
        if tot and fg * 2 > tot:
            k = votes.most_common(1)[0][0]
            cs = cols[k]
            op[i, j] = tuple(sum(c[t] for c in cs) // len(cs) for t in range(3)) + (255,)
# lone pixels with nothing beside them are leftovers, not art
for j in range(N):
    for i in range(N):
        if op[i, j][3] and not any(0 <= i + a < N and 0 <= j + b < N and op[i + a, j + b][3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            op[i, j] = (0, 0, 0, 0)
out.save(OUT)
print('wrote', OUT, N)
