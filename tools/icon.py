#!/usr/bin/env python3
"""Draws the launcher icon: own stencil lettering, cut corners, black field, one red accent.
Usage: icon.py res   writes res/drawable/launcher_{field,mark}.xml (CD monogram)
       icon.py svg F writes a preview sheet (word and monogram; circle, rounded, 48 px)"""
import pathlib, sys
WHITE, RED, GRID, BLACK = '#FFFFFF', '#FF2D46', '#34343A', '#000000'


def letter(ch, w, h, s, t, c, g):
    """Polygons in a w x h cell: stem s, bar t, corner cut c, stencil gap g."""
    a, b = (h - g) / 2, (h + g) / 2
    if ch == 'C':
        return [[(c, 0), (w, 0), (w - t, t), (s, t), (s, a), (0, a), (0, c)],
                [(0, b), (s, b), (s, h - t), (w - t, h - t), (w, h), (c, h), (0, h - c)]]
    if ch == 'D':
        return [[(0, 0), (w - c, 0), (w, c), (w, a), (w - s, a), (w - s, t), (0, t)],
                [(0, t + g), (s, t + g), (s, h - t), (w - s, h - t), (w - s, b), (w, b), (w, h - c), (w - c, h), (0, h)]]
    m, n = (h - t) / 2, (h + t) / 2  # middle bar
    if ch == 'E':
        return [[(0, 0), (w, 0), (w - t, t), (0, t)], [(0, t + g), (s, t + g), (s, m), (w - t, m), (w - t, n), (s, n), (s, h - t), (w - t, h - t), (w, h), (c, h), (0, h - c)]]
    if ch == 'B':
        return [[(0, 0), (w - c, 0), (w, c), (w, m), (w - c / 2, h / 2), (w - s, h / 2), (w - s, t), (0, t)],
                [(0, t + g), (s, t + g), (s, m), (w - s - g, m), (w - s - g, n), (s, n), (s, h - t), (w - s, h - t), (w - s, h / 2 + g), (w - c / 2, h / 2 + g), (w, n + g), (w, h - c), (w - c, h), (0, h)]]
    if ch == 'R':
        return [[(0, 0), (w - c, 0), (w, c), (w, n - c), (w - c, n), (s + g, n), (s + g, m), (w - s, m), (w - s, t), (0, t)],
                [(0, t + g), (s, t + g), (s, h), (0, h)], [(w - s - t, n + g), (w - t, n + g), (w, h), (w - s, h)]]
    if ch == 'Y':
        x = (w - s) / 2
        return [[(0, 0), (s, 0), (x + s - g / 2, m), (x + s - g / 2, h), (x, h), (x, n - g)], [(w - s, 0), (w, 0), (x + s + g / 2, n - g), (x + s + g / 2, m - t / 2)]]
    if ch == 'K':
        return [[(0, 0), (s, 0), (s, h), (0, h)], [(w - s, 0), (w, 0), (s + g + s, h / 2), (w, h), (w - s, h), (s + g, h / 2)]]
    raise KeyError(ch)


def path(polys, x=0, y=0):
    return ''.join('M' + 'L'.join(f'{round(px + x, 2):g},{round(py + y, 2):g}' for px, py in p) + 'Z' for p in polys)


def row(text, x, y, w, h, gap, **k): return ''.join(path(letter(ch, w, h, **k), x + i * (w + gap), y) for i, ch in enumerate(text))


def rect(l, t, r, b): return f'M{l},{t}H{r}V{b}H{l}Z'


def word():
    w, h, gap = 11, 13.6, 1.5; k = dict(s=3.3, t=2.9, c=2.2, g=1); x = 54 - (5 * w + 4 * gap) / 2; y = 54 - h - gap / 2 - .5; y2 = 54 + gap / 2 + .5
    tag = [[(0, 0), (w, 0), (w, h - 3), (w - 3, h), (0, h)]]; p = [[(3, 3.2), (5.4, 3.2), (8.6, 6.8), (5.4, 10.4), (3, 10.4), (6.2, 6.8)]]
    return [(row('CYBER', x, y, w, h, gap, **k), WHITE), (path(tag, x, y2), RED), (path(p, x, y2), WHITE), (row('DECK', x + w + gap, y2, w, h, gap, **k), WHITE)]


def monogram():
    w, h, gap = 25.5, 34, 2.6; k = dict(s=8, t=7.4, c=5.5, g=2.4); x = 54 - (2 * w + gap) / 2; y = 54 - h / 2
    dx = x + w + gap
    return [(row('CD', x, y, w, h, gap, **k), WHITE), (rect(dx + 10.4, y + 11.6, dx + 15.1, y + h - 9.8), RED)]


def field():
    d = ''.join(rect(v - .2, 0, v + .2, 108) for v in (30, 78)) + ''.join(rect(0, v - .2, 108, v + .2) for v in (30, 78))
    return [(rect(0, 0, 108, 108), BLACK), (d, GRID)]


def vector(shapes):
    return '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n' + \
        ''.join(f' <path android:fillColor="{c}" android:pathData="{d}"/>\n' for d, c in shapes) + '</vector>\n'


if __name__ == '__main__':
    if sys.argv[1] == 'res':
        out = pathlib.Path(__file__).resolve().parents[1] / 'res/drawable'
        (out / 'launcher_field.xml').write_text(vector(field())); (out / 'launcher_mark.xml').write_text(vector(monogram()))
    else:
        s = '<svg xmlns="http://www.w3.org/2000/svg" width="1100" height="860"><rect width="1100" height="860" fill="#5b6068"/>'
        for r, mark in enumerate((word(), monogram())):
            body = ''.join(f'<path fill="{c}" d="{d}"/>' for d, c in field() + mark)
            for i, (x, size, rx) in enumerate(((20, 400, 100), (440, 400, 200), (880, 96, 24), (880, 48, 24))):
                y = 20 + r * 420 + (150 if i == 3 else 0)
                s += f'<svg x="{x}" y="{y}" width="{size}" height="{size}" viewBox="18 18 72 72"><clipPath id="c{r}{i}"><rect x="18" y="18" width="72" height="72" rx="{rx * 72 / size}"/></clipPath><g clip-path="url(#c{r}{i})">{body}</g></svg>'
        pathlib.Path(sys.argv[2]).write_text(s + '</svg>')
