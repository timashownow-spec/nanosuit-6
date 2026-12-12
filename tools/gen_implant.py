#!/usr/bin/env python3
"""
Генератор текстуры подкожного импланта на спине (чип нано-костюма).

Рисует «заднюю грань» тела 32x48 пикселя (в 4 раза детальнее ванильной 8x12) в атлас 128x128:
  - рубец вдоль позвоночника,
  - вдавленные борозды вокруг портов (рельеф: тёмная кромка + светлый блик),
  - шестигранный порт с линзой и синим светодиодом,
  - два ромбовидных порта,
  - отдельная текстура свечения: светодиоды и «нанолинии» в бороздах.

Запуск из корня репозитория:  python3 tools/gen_implant.py
Только стандартная библиотека Python.
"""
import math
import os
import random
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src/main/resources/assets/nanosuit/textures/models')

W = H = 128
# Куб 32x48x16 с texOffs(0,0): задняя грань начинается в (2*16+32, 16) = (64, 16).
OX, OY = 64, 16
FW, FH = 32, 48
SQ3 = math.sqrt(3.0)

rng = random.Random(11)
skin = [[(0, 0, 0, 0)] * W for _ in range(H)]
glow = [[(0, 0, 0, 0)] * W for _ in range(H)]


def over(img, x, y, c):
    """Накладывает цвет c=(r,g,b,a) на пиксель грани (x, y) с учётом прозрачности."""
    if not (0 <= x < FW and 0 <= y < FH):
        return
    px, py = OX + x, OY + y
    d = img[py][px]
    sa = c[3] / 255.0
    da = d[3] / 255.0
    oa = sa + da * (1.0 - sa)
    if oa <= 0.0:
        return
    out = tuple(int((c[i] * sa + d[i] * da * (1.0 - sa)) / oa) for i in range(3))
    img[py][px] = out + (int(oa * 255),)


def clamp(v):
    return max(0, min(255, int(v)))


def hexn(dx, dy):
    """«Радиус» точки относительно центра правильного шестиугольника с вершинами сверху и снизу."""
    return max(abs(dx) * 2.0 / SQ3, abs(dy) + abs(dx) / SQ3)


def diam(dx, dy, hw, hh):
    return abs(dx) / hw + abs(dy) / hh


# ---------------------------------------------------------------- геометрия
HEX = (16.0, 9.5, 4.0)        # центр x, y и радиус гекс-порта
D1 = (16.0, 23.5, 3.4, 5.6)   # ромб 1: центр, полуширина, полувысота
D2 = (16.0, 42.0, 3.0, 4.6)   # ромб 2


def groove(x, y):
    """Маска борозд (вдавленных линий вокруг портов), x и y - целые пиксели грани."""
    cx, cy = x + 0.5, y + 0.5
    # кольцо вокруг гекс-порта
    n = hexn(cx - HEX[0], cy - HEX[1])
    if HEX[2] + 2.6 <= n <= HEX[2] + 4.0:
        return True
    # «)(» вокруг ромба 1
    if 18 <= y <= 29 and x in (10, 21):
        return True
    # «)(» вокруг ромба 2
    if 37 <= y <= 47 and x in (11, 20):
        return True
    # пунктир вдоль позвоночника между портами
    if x in (15, 16) and 30 <= y <= 36 and y % 3 != 0:
        return True
    if x in (15, 16) and 0 <= y <= 1:
        return True
    return False


def draw_scar():
    """Светлый рубец вдоль позвоночника, чуть извилистый."""
    for y in range(2, 47):
        wob = math.sin(y * 0.45) * 0.8 + math.sin(y * 0.17) * 0.6
        for x in range(8, 24):
            dist = abs(x + 0.5 - 16.0 - wob)
            if dist < 2.8:
                a = 80 * (1.0 - dist / 2.8) + rng.randint(-8, 8)
                over(skin, x, y, (214, 160, 140, clamp(a)))


def draw_grooves():
    mask = {(x, y) for y in range(FH) for x in range(FW) if groove(x, y)}
    for y in range(FH):
        for x in range(FW):
            if (x, y) in mask:
                over(skin, x, y, (52, 26, 20, 165))              # дно борозды
            elif (x - 1, y - 1) in mask:
                over(skin, x, y, (255, 226, 206, 105))           # блик на кромке
            elif (x + 1, y + 1) in mask:
                over(skin, x, y, (60, 30, 24, 60))               # тень у края
    # нанолинии в бороздах: светятся в отдельной текстуре
    for (x, y) in mask:
        if (x + y) % 3 == 0:
            over(glow, x, y, (60, 255, 170, 120))


def casing(dx, dy, span):
    """Цвет белого корпуса порта: светлее слева-сверху, темнее справа-снизу."""
    t = (dx + dy) / (2.0 * span)
    v = 236 - 34 * t
    return (clamp(v), clamp(v + 3), clamp(v + 8), 255)


def draw_hex_port():
    cx, cy, r = HEX
    for y in range(FH):
        for x in range(FW):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            n = hexn(dx, dy)
            if n > r:
                continue
            if n > r - 1.1:
                over(skin, x, y, (158, 166, 180, 255))           # кромка
            elif n < 2.0:
                over(skin, x, y, (34, 42, 58, 255))              # линза
            else:
                over(skin, x, y, casing(dx, dy, r))
    over(skin, int(cx - 1), int(cy - 1), (120, 140, 170, 255))   # блик на линзе
    # синий светодиод: 2x2 пикселя + ореол в glow
    lx, ly = int(cx + 2), int(cy - 3)
    for ox in range(2):
        for oy in range(2):
            over(skin, lx + ox, ly + oy, (70, 150, 255, 255))
            over(glow, lx + ox, ly + oy, (130, 200, 255, 255))
    for ox in range(-1, 3):
        for oy in range(-1, 3):
            if not (0 <= ox < 2 and 0 <= oy < 2):
                over(glow, lx + ox, ly + oy, (70, 150, 255, 90))


def draw_diamond(spec, led_dy):
    cx, cy, hw, hh = spec
    for y in range(FH):
        for x in range(FW):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = diam(dx, dy, hw, hh)
            if d > 1.0:
                continue
            if d > 0.78:
                over(skin, x, y, (158, 166, 180, 255))           # кромка
            else:
                over(skin, x, y, casing(dx, dy, hh))
    # тёмный разъём в верхней половине и зелёный индикатор снизу
    for y in range(int(cy - hh * 0.5), int(cy + 0.5)):
        for x in range(int(cx - 1), int(cx + 1)):
            over(skin, x, y, (30, 34, 44, 255))
    ly = int(cy + led_dy)
    over(skin, int(cx), ly, (80, 255, 150, 255))
    over(glow, int(cx), ly, (110, 255, 180, 255))
    over(glow, int(cx) - 1, ly, (60, 255, 150, 70))
    over(glow, int(cx) + 1, ly, (60, 255, 150, 70))


def write_png(path, img):
    h, w = len(img), len(img[0])
    raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in img)

    def chunk(t, d):
        c = struct.pack('>I', len(d)) + t + d
        return c + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)

    png = (b'\x89PNG\r\n\x1a\n'
           + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
           + chunk(b'IDAT', zlib.compress(raw, 9))
           + chunk(b'IEND', b''))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as fh:
        fh.write(png)


def main():
    draw_scar()
    draw_grooves()
    draw_hex_port()
    draw_diamond(D1, 3.6)
    draw_diamond(D2, 3.0)
    write_png(os.path.join(TEX, 'nano_implant.png'), skin)
    write_png(os.path.join(TEX, 'nano_implant_glow.png'), glow)
    print('ok: implant textures written')


if __name__ == '__main__':
    main()
