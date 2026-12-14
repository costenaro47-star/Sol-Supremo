#!/usr/bin/env python3
"""Gera as texturas de particula (chama/brasa dourada) e o icone do item.
Uso: python3 tools/gen_assets.py   (precisa de Pillow e numpy)
"""
import os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "solsupremo")
PART = os.path.join(ROOT, "textures", "particle")
ITEM = os.path.join(ROOT, "textures", "item")
os.makedirs(PART, exist_ok=True)
os.makedirs(ITEM, exist_ok=True)


def ramp(v):
    """v em 0..1 -> RGB: laranja escuro -> dourado -> branco quente."""
    stops = [
        (0.00, (190, 70, 10)),
        (0.35, (255, 150, 20)),
        (0.65, (255, 215, 70)),
        (1.00, (255, 252, 225)),
    ]
    v = np.clip(v, 0, 1)
    out = np.zeros(v.shape + (3,), dtype=np.float32)
    for (a, ca), (b, cb) in zip(stops[:-1], stops[1:]):
        m = (v >= a) & (v <= b)
        t = ((v - a) / (b - a))[m][:, None]
        out[m] = np.array(ca) * (1 - t) + np.array(cb) * t
    return out


def flame(size, frame, seed):
    rng = np.random.default_rng(seed)
    ys, xs = np.mgrid[0:size, 0:size].astype(np.float32)
    cx = (size - 1) / 2.0
    u = (xs - cx) / (size / 2.0)          # -1..1
    v = 1.0 - ys / (size - 1)             # 1 topo .. 0 base
    wobble = np.sin(v * 6.0 + frame * 1.3) * 0.12 * (1 - v)
    width = (0.25 + 0.7 * np.sin(np.clip(v, 0, 1) * np.pi * 0.85) ** 0.8) * (1.0 - 0.25 * frame / 5.0)
    d = np.abs(u - wobble) / np.maximum(width, 1e-3)
    body = np.clip(1.0 - d, 0, 1) ** 1.4
    noise = rng.random((size, size)).astype(np.float32)
    body *= 0.8 + 0.2 * noise
    heat = np.clip(body * (1.1 - 0.5 * v), 0, 1)
    rgb = ramp(heat)
    img = np.zeros((size, size, 4), dtype=np.uint8)
    img[..., :3] = rgb.astype(np.uint8)
    img[..., 3] = (np.clip(body * 1.6, 0, 1) * 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


def ember(size, frame):
    ys, xs = np.mgrid[0:size, 0:size].astype(np.float32)
    c = (size - 1) / 2.0
    r = np.sqrt((xs - c) ** 2 + (ys - c) ** 2) / (size / 2.0)
    r = r * (1.0 + 0.12 * frame)
    glow = np.clip(1.0 - r, 0, 1) ** 1.8
    rgb = ramp(glow * 1.1)
    img = np.zeros((size, size, 4), dtype=np.uint8)
    img[..., :3] = rgb.astype(np.uint8)
    img[..., 3] = (np.clip(glow * 1.5, 0, 1) * 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


for i in range(1, 6):
    flame(32, i, 100 + i).save(os.path.join(PART, f"solar_flame_{i}.png"))
for i in range(1, 6):
    ember(16, i).save(os.path.join(PART, f"solar_ember_{i}.png"))


# Icone do item: sol dourado com raios.
size = 16
img = np.zeros((size, size, 4), dtype=np.uint8)
ys, xs = np.mgrid[0:size, 0:size].astype(np.float32)
cx = cy = 7.5
r = np.sqrt((xs - cx) ** 2 + (ys - cy) ** 2)
ang = np.arctan2(ys - cy, xs - cx)
core = r <= 3.6
rays = (r > 4.2) & (r <= 7.4) & (np.cos(ang * 8) > 0.55)
ring = (r > 3.6) & (r <= 4.2)
heat = np.clip(1.0 - r / 4.0, 0, 1)
rgb = ramp(heat * 0.9 + 0.1)
for m, tint in ((core, 1.0), (ring, 0.8), (rays, 0.55)):
    img[m, :3] = (rgb[m] * tint + np.array([255, 190, 40]) * (1 - tint)).astype(np.uint8)
    img[m, 3] = 255
Image.fromarray(img, "RGBA").save(os.path.join(ITEM, "solar_essence.png"))
print("ok")


# Icone do Rhitta: machado de lamina em meia-lua dourada, cabo diagonal.
rh = np.zeros((16, 16, 4), dtype=np.uint8)
ys, xs = np.mgrid[0:16, 0:16].astype(np.float32)
outer = np.sqrt((xs - 10.5) ** 2 + (ys - 4.5) ** 2) <= 5.6
inner = np.sqrt((xs - 8.2) ** 2 + (ys - 6.8) ** 2) <= 4.1
blade = outer & ~inner
edge = np.sqrt((xs - 10.5) ** 2 + (ys - 4.5) ** 2)
heat = np.clip((edge - 3.0) / 3.0, 0, 1)
brgb = ramp(heat * 0.95 + 0.05)
rh[blade, :3] = brgb[blade].astype(np.uint8)
rh[blade, 3] = 255
for i in range(10):
    x, y = 2 + i * 0.9, 14 - i * 0.95
    xi, yi = int(round(x)), int(round(y))
    if 0 <= xi < 16 and 0 <= yi < 16:
        rh[yi, xi] = (110, 62, 24, 255)
        if xi + 1 < 16 and i < 8:
            rh[yi, xi + 1] = (70, 38, 14, 255)
Image.fromarray(rh, "RGBA").save(os.path.join(ITEM, "rhitta.png"))
