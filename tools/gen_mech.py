#!/usr/bin/env python3
"""
Генератор МЕХА (усиленные пластины): отдельная, не гуманоидная модель - тяжёлый синий шагающий мех
с «птичьими» ногами (бедро вперёд, голень назад), горбатым корпусом, ранцем с баком, плечевыми
стволами и кабиной, в которой при снятой маске видна голова игрока.

Из одного описания создаёт:
  1) textures/models/nano_mech.png        - основная текстура 256x256
  2) textures/models/nano_mech_glow.png   - светящиеся пиксели
  3) textures/models/nano_mech_form.png   - синий «нано-силуэт» для вспышки при сборке
  4) textures/particle/nano_pixel_blue.png
  5) client/NanoMechModel.java            - иерархия костей и кубов + список деталей (порядок сборки от реактора)
  6) tools/mech_preview.json              - данные для предпросмотра (tools/mech_preview.html)

Запуск из корня репозитория:  python3 tools/gen_mech.py   (только стандартная библиотека Python)

Система координат как в Minecraft-моделях: единицы 1/16 блока, y вниз, спереди z < 0, земля на y = 24.
Кубы и кости заданы в ЛОКАЛЬНЫХ осях своей кости (кость повёрнута - куб поворачивается вместе с ней).
Для сторон 'mirror' описывается правая сторона (x < 0), левая строится зеркально.
"""
import json
import math
import os
import random
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src/main/resources/assets/nanosuit/textures')
JAVA = os.path.join(ROOT, 'src/main/java/com/example/nanosuit/client/NanoMechModel.java')
PREVIEW = os.path.join(ROOT, 'tools/mech_preview.json')
W = H = 256

PALETTE = {
    'plate': (44, 86, 164),
    'light': (92, 140, 222),
    'dark': (22, 36, 70),
    'seam': (10, 18, 38),
    'white': (196, 214, 236),
    'tan': (178, 150, 84),
    'black': (26, 27, 32),
    'steel': (118, 128, 142),
}
GLOW = {
    'cyan': ((90, 225, 255), (16, 72, 92)),
    'red': ((255, 64, 52), (110, 20, 18)),
    'amber': ((255, 190, 60), (112, 76, 18)),
}
MUD = [(92, 66, 44), (112, 80, 52), (74, 52, 36)]

rng = random.Random(11)
base = [[(0, 0, 0, 0)] * W for _ in range(H)]
glow = [[(0, 0, 0, 0)] * W for _ in range(H)]


def clamp(v):
    return max(0, min(255, v))


def shade(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d), 255)


def put(img, x, y, c):
    if 0 <= x < W and 0 <= y < H:
        img[y][x] = c


def paint_face(x0, y0, w, h, tone='plate'):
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
    if w >= 6 and h >= 4:  # заклёпки по углам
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
    elif pattern == 'border':
        if w >= 5 and h >= 5:
            for x in range(x0 + 1, x0 + w - 1):
                pts += [(x, y0 + 1), (x, y0 + h - 2)]
            for y in range(y0 + 2, y0 + h - 2):
                pts += [(x0 + 1, y), (x0 + w - 2, y)]
        else:
            return glow_points(x0, y0, w, h, 'full')
    elif pattern.startswith('row'):  # row4 - горизонтальная строка по всей ширине грани
        r = int(pattern[3:])
        for x in range(x0, x0 + w):
            pts.append((x, y0 + r))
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


def paint_cube(u, v, w, h, d, tone='plate', glow_spec=None, tones=None):
    fs = faces(u, v, w, h, d)
    for name, (x0, y0, fw, fh) in fs.items():
        paint_face(x0, y0, fw, fh, (tones or {}).get(name, tone))
    for name, (pattern, color) in (glow_spec or {}).items():
        x0, y0, fw, fh = fs[name]
        apply_glow(x0, y0, fw, fh, pattern, color)
    return fs



# ---------------------------------------------------------------- декор граней

def op_vents(x0, y0, w, h):
    if w < 4 or h < 5:
        return
    for i in range(3):
        y = y0 + 1 + i * 2
        if y < y0 + h - 1:
            for x in range(x0 + 1, x0 + w - 1):
                put(base, x, y, shade(PALETTE['seam'], 0))


def op_triangle(x0, y0, w, h):
    if w < 4 or h < 4:
        return
    r, d = GLOW['red']
    for (dx, dy) in ((0, 0), (1, 0), (2, 0), (1, 1)):
        put(base, x0 + 1 + dx, y0 + 1 + dy, d + (255,))
    put(glow, x0 + 2, y0 + 1, r + (255,))


def op_stripe(x0, y0, w, h):
    if w < 4 or h < 4:
        return
    y = y0 + h // 2
    for x in range(x0 + 1, x0 + w - 1):
        put(base, x, y, shade(PALETTE['white'], rng.randint(-6, 4)))


def op_mud(x0, y0, w, h):
    for x in range(x0, x0 + w):
        if rng.random() < 0.7:
            ln = rng.randint(1, max(2, h * 2 // 5))
            for k in range(ln):
                put(base, x, y0 + h - 1 - k, MUD[rng.randint(0, 2)] + (255,))


def op_panel(x0, y0, w, h):
    if w < 6 or h < 6:
        return
    c = shade(PALETTE['seam'], 0)
    for x in range(x0 + 2, x0 + w - 2):
        put(base, x, y0 + 2, c)
        put(base, x, y0 + h - 3, c)
    for y in range(y0 + 2, y0 + h - 2):
        put(base, x0 + 2, y, c)
        put(base, x0 + w - 3, y, c)


OPS = {'vents': op_vents, 'triangle': op_triangle, 'stripe': op_stripe, 'mud': op_mud, 'panel': op_panel}


def paint_cube(u, v, w, h, d, tone='plate', glow_spec=None, tones=None, decor=None):
    fs = faces(u, v, w, h, d)
    for name, (x0, y0, fw, fh) in fs.items():
        paint_face(x0, y0, fw, fh, (tones or {}).get(name, tone))
    for name, ops in (decor or {}).items():
        x0, y0, fw, fh = fs[name]
        for op in ops:
            OPS[op](x0, y0, fw, fh)
    for name, (pattern, color) in (glow_spec or {}).items():
        x0, y0, fw, fh = fs[name]
        apply_glow(x0, y0, fw, fh, pattern, color)
    return fs


_cx, _cy, _rowh = 0, 0, 0  # свободное место начинается ниже ванильных областей (y >= 32)


def alloc(rw, rh):
    global _cx, _cy, _rowh
    if _cx + rw > W:
        _cx, _cy, _rowh = 0, _cy + _rowh, 0
    pos = (_cx, _cy)
    _cx += rw
    _rowh = max(_rowh, rh)
    if _cy + rh > H:
        raise SystemExit('Не хватило места в атласе текстуры')
    return pos


def f(v):
    return repr(float(v)) + 'F'



# ---------------------------------------------------------------- кости и кубы
# BONES: (имя, родитель, смещение от опоры родителя (в осях родителя), поворот покоя (x, y, z) рад, mirror)
#   у корня (родитель None) смещение - абсолютное, земля на y = 24.
LEAN = 0.45  # наклон корпуса вперёд
BONES = [
    ('hip',    None,    (0, 7, 0),        (0, 0, 0),            False),
    ('torso',  'hip',   (0, 0, 0),        (LEAN, 0, 0),         False),
    ('head',   'torso', (0, -12, -4),     (-LEAN, 0, 0),        False),
    ('rarm',   'torso', (-11, -10, -1),   (-LEAN, 0, 0),        True),
    ('rfore',  'rarm',  (0, 9, 0),        (-0.3, 0, 0),         True),
    ('rgun',   'torso', (-9, -14, -2),    (-LEAN, 0, 0),        True),
    ('rleg',   'hip',   (-6, 1, 0),       (-0.5, 0, 0),         True),
    ('rshin',  'rleg',  (0, 8, 0),        (1.05, 0, 0),         True),
    ('rfoot',  'rshin', (0, 9.5, 0),      (-0.55, 0, 0),        True),
]

# CUBES: (кость, имя, (w,h,d), (x,y,z) в осях кости, тон, свечение, декор, mask)
#   mask=True - деталь маски (растворяется, когда маска снята)
CUBES = [
    # ТАЗ
    ('hip', 'pelvis', (14, 5, 10), (-7, -3, -5), 'dark', {'front': ('hline', 'amber')},
     {'front': ['panel'], 'right': ['triangle']}, False),
    ('hip', 'rear', (8, 4, 3), (-4, -2, 4.5), 'steel', {'back': ('full', 'cyan')}, {}, False),

    # КОРПУС
    ('torso', 'carapace', (18, 10, 14), (-9, -12, -8), 'plate', {'top': ('vline', 'cyan')},
     {'top': ['stripe', 'panel'], 'right': ['vents'], 'back': ['panel']}, False),
    ('torso', 'chest', (14, 7, 3), (-7, -11, -10.5), 'plate', {'front': ('border', 'cyan')},
     {'front': ['triangle', 'stripe'], 'top': ['stripe']}, False),
    ('torso', 'core', (4, 4, 1), (-2, -9.5, -11.4), 'dark', {'front': ('full', 'cyan')}, {}, False),
    ('torso', 'belly', (12, 4, 3), (-6, -4.5, -9.8), 'plate', {}, {'front': ['vents']}, False),
    ('torso', 'ridge', (4, 2, 14), (-2, -14, -7), 'light', {'top': ('vline', 'cyan')}, {}, False),
    ('torso', 'pack', (12, 11, 6), (-6, -12, 6), 'tan', {}, {'back': ['panel', 'stripe'], 'right': ['panel']}, False),
    ('torso', 'handle', (4, 1, 1), (-2, -13, 9), 'black', {}, {}, False),
    ('torso', 'tank', (10, 6, 10), (-5, -18.5, 4.5), 'steel', {'back': ('border', 'amber')},
     {'top': ['stripe'], 'right': ['panel']}, False),

    # ГОЛОВА / КАБИНА
    ('head', 'collar', (12, 3, 12), (-6, 0.5, -6), 'dark', {}, {'front': ['panel']}, False),
    ('head', 'dome', (14, 12, 14), (-7, -11, -7), 'plate', {'top': ('vline', 'cyan')},
     {'right': ['vents'], 'left': ['vents'], 'back': ['panel'], 'top': ['panel']}, True),
    ('head', 'sensor', (10, 4, 2), (-5, -7, -9), 'black', {'front': ('hline', 'cyan')}, {}, True),
    ('head', 'brow', (12, 2, 4), (-6, -12, -9), 'plate', {}, {'top': ['stripe'], 'front': ['triangle']}, True),
    ('head', 'jaw', (8, 3, 3), (-4, 0, -8.5), 'steel', {}, {'front': ['vents']}, True),
    ('head', 'pod', (3, 5, 5), (-10, -8, -2.5), 'black', {'right': ('full', 'red')}, {}, False),
    ('head', 'antenna', (1, 12, 1), (5, -23, 2), 'dark', {'top': ('full', 'amber')}, {}, False),

    # РУКИ
    ('rarm', 'pad', (9, 6, 11), (-4.5, -4, -5.5), 'plate', {'top': ('border', 'cyan')},
     {'top': ['stripe'], 'right': ['triangle'], 'front': ['panel']}, False),
    ('rarm', 'podfront', (4, 2, 1), (-2, -2.5, -6.5), 'black', {'front': ('full', 'red')}, {}, False),
    ('rarm', 'upper', (5, 9, 6), (-2.5, 1, -3), 'steel', {}, {'right': ['vents']}, False),
    ('rfore', 'elbow', (6, 5, 6), (-3, -2.5, -3), 'dark', {}, {}, False),
    ('rfore', 'bracer', (7, 8, 8), (-3.5, 1, -4), 'plate', {'front': ('hline', 'cyan')},
     {'right': ['vents'], 'back': ['panel']}, False),
    ('rfore', 'pouch', (4, 4, 3), (3, 1.5, -2), 'tan', {}, {'back': ['panel']}, False),
    ('rfore', 'fist', (6, 4, 7), (-3, 9, -3.5), 'black', {}, {}, False),
    ('rfore', 'claw', (2, 4, 2), (-2.5, 13, -3), 'steel', {}, {}, False),
    ('rfore', 'claw2', (2, 4, 2), (0.5, 13, -3), 'steel', {}, {}, False),

    # ПЛЕЧЕВЫЕ СТВОЛЫ
    ('rgun', 'mount', (5, 4, 7), (-2.5, -1, -3), 'dark', {}, {'top': ['stripe']}, False),
    ('rgun', 'shroud', (4, 4, 8), (-2, -1.5, -11), 'plate', {}, {'top': ['stripe'], 'right': ['vents']}, False),
    ('rgun', 'barrel', (2, 2, 16), (-1, -0.5, -19), 'dark', {}, {}, False),
    ('rgun', 'muzzle', (3, 3, 2), (-1.5, -1, -21), 'black', {'front': ('full', 'amber')}, {}, False),
    ('rgun', 'ammo', (3, 5, 4), (-5.5, 0, -1), 'tan', {}, {'right': ['panel']}, False),

    # НОГИ
    ('rleg', 'thigh', (7, 9, 8), (-3.5, -1, -4), 'plate', {}, {'front': ['stripe'], 'top': ['panel']}, False),
    ('rleg', 'slab', (3, 8, 8), (-6.5, 0, -4), 'plate', {'right': ('border', 'cyan')},
     {'right': ['triangle', 'vents']}, False),
    ('rleg', 'front', (7, 6, 2), (-3.5, 0, -6), 'plate', {'front': ('vline', 'cyan')},
     {'front': ['stripe', 'panel']}, False),
    ('rleg', 'hipjoint', (5, 5, 5), (-2.5, -3.5, -2.5), 'dark', {}, {}, False),
    ('rshin', 'knee', (8, 6, 7), (-4, -3, -4.5), 'steel', {'front': ('hline', 'amber')}, {}, False),
    ('rshin', 'shin', (6, 10, 6), (-3, 2, -3), 'plate', {}, {'front': ['panel', 'mud'], 'right': ['mud']}, False),
    ('rshin', 'calf', (2, 7, 5), (-5, 2, -2.5), 'plate', {}, {'right': ['vents', 'mud'], 'front': ['mud']}, False),
    ('rshin', 'guard', (7, 5, 2), (-3.5, 2, -5), 'plate', {'front': ('vline', 'cyan')}, {'front': ['stripe']}, False),
    ('rfoot', 'foot', (9, 3, 14), (-4.5, -2, -9), 'dark', {},
     {'front': ['mud'], 'right': ['mud'], 'left': ['mud'], 'back': ['mud'], 'top': ['stripe']}, False),
    ('rfoot', 'toe', (7, 2, 3), (-3.5, -1.5, -11.5), 'black', {}, {'front': ['mud']}, False),
    ('rfoot', 'heel', (7, 3, 3), (-3.5, -3.5, 2), 'plate', {}, {'back': ['mud']}, False),
]

# ---------------------------------------------------------------- кинематика (для порядка сборки и предпросмотра)


def rot_x(a):
    c, s = math.cos(a), math.sin(a)
    return [[1, 0, 0], [0, c, -s], [0, s, c]]


def rot_y(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, 0, s], [0, 1, 0], [-s, 0, c]]


def rot_z(a):
    c, s = math.cos(a), math.sin(a)
    return [[c, -s, 0], [s, c, 0], [0, 0, 1]]


def mm(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def mv(m, v):
    return tuple(sum(m[i][k] * v[k] for k in range(3)) for i in range(3))


def euler(rx, ry, rz):
    # как ModelPart: сначала Z, затем Y, затем X (rotationZYX)
    return mm(rot_z(rz), mm(rot_y(ry), rot_x(rx)))


def expand_bones():
    """Разворачивает mirror-кости в пары r*/l* и считает мировые (модельные) положения опор."""
    out = []
    for name, parent, off, rot, mir in BONES:
        sides = [(name, parent, off, rot, False)]
        if mir:
            lname = 'l' + name[1:]
            lparent = parent if not (parent and parent[0] == 'r' and parent != 'rleg' and False) else parent
            lpar = ('l' + parent[1:]) if parent and BONE_MIRROR.get(parent) else parent
            sides.append((lname, lpar, (-off[0], off[1], off[2]), (rot[0], -rot[1], -rot[2]), True))
        for n, p, o, r, is_left in sides:
            out.append((n, p, o, r, is_left))
    return out


BONE_MIRROR = {b[0]: b[4] for b in BONES}
XB = expand_bones()
FK = {}  # имя -> (матрица, позиция опоры)
for n, p, o, r, left in XB:
    R = euler(*r)
    if p is None:
        FK[n] = (R, o)
    else:
        PR, PP = FK[p]
        d = mv(PR, o)
        FK[n] = (mm(PR, R), (PP[0] + d[0], PP[1] + d[1], PP[2] + d[2]))


def bone_path(name):
    parent = {n: p for n, p, _, _, _ in XB}
    path = []
    while name is not None:
        path.append(name)
        name = parent[name]
    return list(reversed(path))


def cube_world_center(bone, c):
    (w, h, d), (x, y, z) = c
    R, P = FK[bone]
    d3 = mv(R, (x + w / 2.0, y + h / 2.0, z + d / 2.0))
    return (P[0] + d3[0], P[1] + d3[1], P[2] + d3[2])



def f(v):
    return repr(float(v)) + 'F'


def build():
    """Рисует текстуры, возвращает строки Java (кости, кубы) и список деталей."""
    lines = []
    pieces = []     # (путь костей, имя куба, центр в модельных координатах, mask)
    prev = []       # данные для предпросмотра
    var = {}        # имя кости -> имя переменной Java

    # --- кости
    for n, p, o, r, left in XB:
        var[n] = 'b_' + n
        parent_expr = 'root' if p is None else var[p]
        lines.append(
            f'        PartDefinition {var[n]} = {parent_expr}.addOrReplaceChild("{n}", CubeListBuilder.create(), '
            f'PartPose.offsetAndRotation({f(o[0])}, {f(o[1])}, {f(o[2])}, {f(r[0])}, {f(r[1])}, {f(r[2])}));')

    # --- кубы
    for bone, name, (w, h, d), (x, y, z), tone, glow_spec, dec, mask in CUBES:
        u, v = alloc(2 * (d + w), d + h)
        paint_cube(int(u), int(v), int(w), int(h), int(d), tone, glow_spec, decor=dec)
        for b, mirror in ((bone, False), ('l' + bone[1:] if BONE_MIRROR.get(bone) else None, True)):
            if b is None:
                continue
            bx = -x - w if mirror else x
            cname = name
            m = '.mirror()' if mirror else ''
            lines.append(
                f'        {var[b]}.addOrReplaceChild("{cname}", CubeListBuilder.create().texOffs({u}, {v}){m}'
                f'.addBox({f(bx)}, {f(y)}, {f(z)}, {f(w)}, {f(h)}, {f(d)}), PartPose.ZERO);')
            c = cube_world_center(b, ((w, h, d), (bx, y, z)))
            pieces.append((bone_path(b), cname, c, mask))
            prev.append({'bone': b, 'name': cname, 'size': [w, h, d], 'pos': [bx, y, z], 'tone': tone,
                         'mask': mask})
    return lines, pieces, prev


JAVA_TEMPLATE = """package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Модель меха: отдельная (не гуманоидная) иерархия костей - таз, корпус с наклоном вперёд, голова-кабина,
 * руки с предплечьями, плечевые стволы и «птичьи» ноги (бедро, голень, стопа).
 *
 * ФАЙЛ СГЕНЕРИРОВАН скриптом tools/gen_mech.py - правьте скрипт, а не этот файл.
 */
public final class NanoMechModel {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NanoSuit.MODID, "nano_mech"), "main");

    private NanoMechModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

%LINES%

        return LayerDefinition.create(mesh, 256, 256);
    }

    /** Деталь меха: путь костей от корня, имя куба, момент появления при сборке (0 - у реактора, 1 - самые дальние). */
    public static final class Piece {
        public final String[] path;
        public final String cube;
        public final float reveal;
        /** Деталь маски: растворяется, когда маска снята. */
        public final boolean mask;

        Piece(String[] path, String cube, float reveal, boolean mask) {
            this.path = path;
            this.cube = cube;
            this.reveal = reveal;
            this.mask = mask;
        }
    }

    public static final Piece[] PIECES = {
%PIECES%
    };
}
"""

# Реактор на груди (в системе кости torso): отсюда мех растёт наружу.
REACTOR_BONE, REACTOR_LOCAL = 'torso', (0.0, -8.0, -11.0)


def piece_lines(pieces):
    R, P = FK[REACTOR_BONE]
    d = mv(R, REACTOR_LOCAL)
    reactor = (P[0] + d[0], P[1] + d[1], P[2] + d[2])

    def dist(c):
        return math.sqrt(sum((c[i] - reactor[i]) ** 2 for i in range(3)))

    far = max(dist(c) for _, _, c, _ in pieces)
    out = []
    for path, cube, c, mask in pieces:
        pj = ', '.join('"%s"' % p for p in path)
        out.append('        new Piece(new String[]{%s}, "%s", %sF, %s),'
                   % (pj, cube, round(dist(c) / far, 3), 'true' if mask else 'false'))
    return out


def make_particle_blue():
    img = [[(0, 0, 0, 0)] * 4 for _ in range(4)]
    for y in range(4):
        for x in range(4):
            inner = 1 <= x <= 2 and 1 <= y <= 2
            img[y][x] = (210, 235, 255, 255) if inner else (70, 140, 255, 255)
    return img


def main():
    lines, pieces, prev = build()
    write_png(os.path.join(TEX, 'models/nano_mech.png'), base)
    write_png(os.path.join(TEX, 'models/nano_mech_glow.png'), glow)
    write_png(os.path.join(TEX, 'models/nano_mech_form.png'), make_form())
    write_png(os.path.join(TEX, 'particle/nano_pixel_blue.png'), make_particle_blue())
    with open(JAVA, 'w', encoding='utf-8') as fh:
        fh.write(JAVA_TEMPLATE.replace('%LINES%', '\n'.join(lines)).replace('%PIECES%', '\n'.join(piece_lines(pieces))))
    colors = {k: '#%02x%02x%02x' % v for k, v in PALETTE.items()}
    bones = [{'name': n, 'parent': p, 'off': list(o), 'rot': list(r)} for n, p, o, r, _ in XB]
    with open(PREVIEW, 'w', encoding='utf-8') as fh:
        json.dump({'bones': bones, 'cubes': prev, 'colors': colors}, fh)
    print('ok: %d cubes, %d bones, atlas used up to y=%d' % (len(pieces), len(XB), _cy + _rowh))


def write_png(path, img, mode='RGBA'):
    h = len(img)
    w = len(img[0])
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
    """Синий «нано-силуэт» того же атласа: вспышка в момент рождения детали."""
    img = [[(0, 0, 0, 0)] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            if base[y][x][3] > 0:
                img[y][x] = (90, 170, 255, 255) if (x + y) % 2 == 0 else (50, 120, 230, 255)
    return img


def make_particle_blue():
    img = [[(0, 0, 0, 0)] * 4 for _ in range(4)]
    for y in range(4):
        for x in range(4):
            inner = 1 <= x <= 2 and 1 <= y <= 2
            img[y][x] = (210, 235, 255, 255) if inner else (70, 140, 255, 255)
    return img

if __name__ == '__main__':
    main()
