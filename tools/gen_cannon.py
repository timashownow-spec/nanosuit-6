#!/usr/bin/env python3
"""
Генератор руки-пушки нано-костюма (оригинальный дизайн: угловатый графитовый корпус, боковые лезвия,
барабан снизу, соты вентиляции, светящееся дуло).

Из одного списка деталей создаёт сразу всё, чтобы UV не рассинхронизировались:
  textures/models/nano_cannon.png       - основная текстура 128x64
  textures/models/nano_cannon_glow.png  - светящиеся пиксели
  textures/models/nano_cannon_form.png  - зелёный «нано-силуэт» для анимации сборки из частиц
  client/NanoCannonModel.java           - код 3D-модели

Координаты - в системе правой руки (единицы модели, 16 = 1 блок), начало - плечо:
  +y вдоль руки (при выдвинутой пушке это направление «вперёд», дуло в +y),
  +z вниз при поднятой руке (под пушкой), -z вверх, x = -1 - ось руки.
Грани куба: top = конец у запястья (y мин), bottom = дульный конец (y макс),
front = сторона -z (верх пушки), back = сторона +z (низ), right = x мин, left = x макс.

Запуск из корня репозитория:  python3 tools/gen_cannon.py
Только стандартная библиотека Python.
"""
import os
import random
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src/main/resources/assets/nanosuit/textures/models')
JAVA = os.path.join(ROOT, 'src/main/java/com/example/nanosuit/client/NanoCannonModel.java')
W, H = 128, 64

AXIS_X = -1.0          # ось руки по x; зеркальные детали отражаются относительно неё
WRIST_Y = 11.0         # где пушка «выезжает» из предплечья
Y_FIRST, Y_LAST = 4.0, 29.0

PALETTE = {
    'plate': (46, 50, 58),
    'light': (78, 84, 96),
    'dark': (24, 27, 33),
    'seam': (12, 14, 18),
}
GLOW = {
    'green': ((70, 255, 150), (14, 74, 42)),
    'amber': ((255, 176, 48), (112, 72, 16)),
}

rng = random.Random(21)
base = [[(0, 0, 0, 0)] * W for _ in range(H)]
glow = [[(0, 0, 0, 0)] * W for _ in range(H)]


def clamp(v):
    return max(0, min(255, v))


def shade(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d), 255)


def put(img, x, y, c):
    if 0 <= x < W and 0 <= y < H:
        img[y][x] = c


def paint_face(x0, y0, w, h, tone):
    c = PALETTE[tone]
    for y in range(h):
        for x in range(w):
            d = rng.randint(-3, 3)
            if w >= 3 and h >= 3:
                if y == 0 or x == 0:
                    d += 14
                elif y == h - 1 or x == w - 1:
                    d -= 12
            put(base, x0 + x, y0 + y, shade(c, d))
    if w >= 5 and h >= 5:  # заклёпки по углам
        for rx, ry in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
            put(base, x0 + rx, y0 + ry, shade(PALETTE['light'], 10))


def glow_points(x0, y0, w, h, pattern):
    ins = 1 if (w >= 3 and h >= 3) else 0
    pts = []
    if pattern == 'full':
        for y in range(y0 + ins, y0 + h - ins):
            for x in range(x0 + ins, x0 + w - ins):
                pts.append((x, y))
    elif pattern == 'hline':
        i = 1 if w > 2 else 0
        for x in range(x0 + i, x0 + w - i):
            pts.append((x, y0 + h // 2))
    elif pattern == 'vline':
        i = 1 if h > 2 else 0
        for y in range(y0 + i, y0 + h - i):
            pts.append((x0 + (w - 1) // 2, y))
    elif pattern == 'dots':  # соты: светящиеся точки в шахматном порядке
        for y in range(y0 + ins, y0 + h - ins):
            for x in range(x0 + ins, x0 + w - ins):
                if (x + y) % 2 == 0:
                    pts.append((x, y))
    elif pattern == 'border':
        if w >= 5 and h >= 5:
            for x in range(x0 + 1, x0 + w - 1):
                pts += [(x, y0 + 1), (x, y0 + h - 2)]
            for y in range(y0 + 2, y0 + h - 2):
                pts += [(x0 + 1, y), (x0 + w - 2, y)]
        else:
            return glow_points(x0, y0, w, h, 'full')
    return pts


def apply_glow(x0, y0, w, h, pattern, color):
    bright, dim = GLOW[color]
    for x, y in glow_points(x0, y0, w, h, pattern):
        put(glow, x, y, bright + (255,))
        put(base, x, y, dim + (255,))


def faces(u, v, w, h, d):
    return {
        'top': (u + d, v, w, d),
        'bottom': (u + d + w, v, w, d),
        'right': (u, v + d, d, h),
        'front': (u + d, v + d, w, h),
        'left': (u + d + w, v + d, d, h),
        'back': (u + 2 * d + w, v + d, w, h),
    }


def paint_cube(u, v, w, h, d, tone, glow_spec, tones):
    fs = faces(u, v, w, h, d)
    for name, (x0, y0, fw, fh) in fs.items():
        paint_face(x0, y0, fw, fh, tones.get(name, tone))
    for name, (pattern, color) in glow_spec.items():
        x0, y0, fw, fh = fs[name]
        apply_glow(x0, y0, fw, fh, pattern, color)


# (имя, (w, h, d), (x, y, z), раздувание, тон, свечение, тона граней, симметрия по x)
PARTS = [
    # предплечье-наруч, из которого выезжает пушка
    ('bracer', (6, 8, 6), (-4.0, 4.0, -3.0), 0.0, 'plate',
     {'front': ('hline', 'green'), 'back': ('hline', 'green'),
      'right': ('hline', 'green'), 'left': ('hline', 'green')}, {}, False),
    # энергоячейка сверху
    ('cell', (3, 4, 2), (-2.5, 5.0, -5.0), 0.0, 'dark',
     {'front': ('full', 'green')}, {}, False),
    # ствольная коробка
    ('receiver', (5, 7, 5), (-3.5, 12.0, -3.0), 0.0, 'plate',
     {'right': ('vline', 'green'), 'left': ('vline', 'green'), 'front': ('border', 'green')}, {}, False),
    # планка прицела с янтарным кончиком
    ('rail', (1, 9, 1), (-1.5, 13.0, -4.0), 0.0, 'dark',
     {'bottom': ('full', 'amber')}, {}, False),
    # барабан снизу
    ('drum', (4, 5, 5), (-3.0, 13.0, 2.0), 0.0, 'dark',
     {'right': ('hline', 'amber'), 'left': ('hline', 'amber'), 'back': ('border', 'amber')}, {}, False),
    # ствол
    ('barrel', (4, 7, 4), (-3.0, 19.0, -2.5), 0.0, 'plate',
     {'front': ('vline', 'green')}, {}, False),
    # боковые соты вентиляции
    ('vent', (1, 5, 3), (-4.0, 20.0, -1.5), 0.0, 'dark',
     {'right': ('dots', 'green')}, {}, True),
    # боковые лезвия и их острия
    ('blade', (1, 14, 2), (-5.5, 14.0, -0.5), 0.0, 'plate',
     {'right': ('vline', 'green')}, {}, True),
    ('bladetip', (1, 3, 1), (-5.5, 28.0, 0.0), 0.0, 'dark',
     {'bottom': ('full', 'green')}, {}, True),
    # дульный срез: тёмный проём с кольцом свечения
    ('muzzle', (5, 3, 5), (-3.5, 26.0, -3.0), 0.0, 'dark',
     {'bottom': ('border', 'green')}, {'bottom': 'seam'}, False),
]

_cx, _cy, _rowh = 0, 0, 0


def alloc(rw, rh):
    global _cx, _cy, _rowh
    if _cx + rw > W:
        _cx, _cy, _rowh = 0, _cy + _rowh, 0
    pos = (_cx, _cy)
    _cx += rw
    _rowh = max(_rowh, rh)
    if _cy + rh > H:
        raise SystemExit('Не хватило места в атласе текстуры пушки')
    return pos


def f(v):
    return repr(float(v)) + 'F'


def build():
    lines, pieces = [], []
    for name, (w, h, d), (x, y, z), deform, tone, glow_spec, tones, sym in PARTS:
        u, v = alloc(2 * (d + w), d + h)
        paint_cube(u, v, w, h, d, tone, glow_spec, tones)
        reveal = max(0.0, min(1.0, (y + h / 2.0 - Y_FIRST) / (Y_LAST - Y_FIRST)))

        def emit(cname, bx, mirror):
            m = '.mirror()' if mirror else ''
            lines.append(
                f'        root.addOrReplaceChild("{cname}", CubeListBuilder.create().texOffs({u}, {v}){m}'
                f'.addBox({f(bx)}, {f(y)}, {f(z)}, {f(w)}, {f(h)}, {f(d)}, new CubeDeformation({f(deform)})), '
                f'PartPose.ZERO);')
            pieces.append((cname, round(reveal, 3)))

        if sym:
            emit(name + '_r', x, False)
            emit(name + '_l', 2.0 * AXIS_X - x - w, True)
        else:
            emit(name, x, False)
    return lines, pieces


JAVA_TEMPLATE = '''package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Рука-пушка: набор кубов в системе правой руки (дуло вдоль +y руки). Рисуется слоем NanoCannonLayer
 * на правой руке; каждая деталь - отдельная часть, чтобы собираться из наночастиц по очереди.
 *
 * ФАЙЛ СГЕНЕРИРОВАН скриптом tools/gen_cannon.py - правьте скрипт, а не этот файл.
 */
public final class NanoCannonModel {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NanoSuit.MODID, "nano_cannon"), "main");

    /** Где пушка выезжает из предплечья (единицы модели вдоль руки). */
    public static final float WRIST_Y = %WRIST%F;

    private NanoCannonModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

%PARTS%

        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Деталь и момент её появления при выдвижении: 0 - у запястья, 1 - у дула. */
    public static final class Piece {
        public final String name;
        public final float reveal;

        Piece(String name, float reveal) {
            this.name = name;
            this.reveal = reveal;
        }
    }

    public static final Piece[] PIECES = {
%PIECES%
    };
}
'''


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


def make_form():
    """Зелёный «нано-силуэт»: тот же атлас, все непрозрачные пиксели - яркие зелёные."""
    img = [[(0, 0, 0, 0)] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            if base[y][x][3] > 0:
                img[y][x] = (60, 255, 150, 255) if (x + y) % 2 == 0 else (30, 200, 110, 255)
    return img


def main():
    lines, pieces = build()
    write_png(os.path.join(TEX, 'nano_cannon.png'), base)
    write_png(os.path.join(TEX, 'nano_cannon_glow.png'), glow)
    write_png(os.path.join(TEX, 'nano_cannon_form.png'), make_form())
    piece_lines = ['        new Piece("%s", %sF),' % (n, r) for n, r in pieces]
    with open(JAVA, 'w', encoding='utf-8') as fh:
        fh.write(JAVA_TEMPLATE
                 .replace('%WRIST%', repr(float(WRIST_Y)))
                 .replace('%PARTS%', '\n'.join(lines))
                 .replace('%PIECES%', '\n'.join(piece_lines)))
    print('ok: %d cubes, atlas used up to y=%d' % (len(pieces), _cy + _rowh))


if __name__ == '__main__':
    main()
