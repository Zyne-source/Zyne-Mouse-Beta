#!/usr/bin/env python3
"""Cek kontras WCAG untuk pasangan warna di tokens.json. Hanya pustaka standar.

Pemakaian: python3 contrast.py replica/design/tokens.json
Keluar dengan kode 1 kalau ada pasangan yang di bawah batas minimumnya.
"""
import json
import sys


def hex_to_rgb(h):
    h = h.lstrip("#")
    if len(h) == 8:  # AARRGGBB -> abaikan alfa
        h = h[2:]
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def channel(c):
    c = c / 255.0
    return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4


def luminance(rgb):
    r, g, b = (channel(x) for x in rgb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def ratio(fg, bg):
    l1, l2 = luminance(hex_to_rgb(fg)), luminance(hex_to_rgb(bg))
    hi, lo = max(l1, l2), min(l1, l2)
    return (hi + 0.05) / (lo + 0.05)


def main(path):
    with open(path, encoding="utf-8") as f:
        t = json.load(f)
    colors = t["color"]
    failed = 0
    print(f"{'pasangan':58} {'rasio':>6} {'min':>5}  hasil")
    for p in t["pairs"]:
        r = ratio(colors[p["fg"]], colors[p["bg"]])
        ok = r >= p["min"]
        failed += 0 if ok else 1
        print(f"{p['name']:58} {r:6.2f} {p['min']:5.1f}  {'LULUS' if ok else 'GAGAL'}")
    print(f"\n{len(t['pairs']) - failed} lulus, {failed} gagal")
    return 1 if failed else 0


if __name__ == "__main__":
    if len(sys.argv) != 2:
        print(__doc__)
        sys.exit(2)
    sys.exit(main(sys.argv[1]))
