#!/usr/bin/env python3
"""
Генератор модели нано-костюма (оригинальный дизайн «графит + зелёное/янтарное свечение»).

Создаёт из одного списка деталей сразу три вещи, чтобы UV никогда не рассинхронизировались:
  1) textures/models/nano_suit.png       - основная текстура 128x128
  2) textures/models/nano_suit_glow.png  - светящиеся пиксели (рисуются отдельным проходом)
  3) client/NanoSuitModel.java           - код 3D-модели (дополнительные кубы поверх брони)
  4) textures/item/nano_suit.png         - иконка предмета

Запуск из корня репозитория:  python3 tools/gen_suit.py
Только стандартная библиотека Python.
"""
import os
import random
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src/main/resources/assets/nanosuit/textures')
JAVA = os.path.join(ROOT, 'src/main/java/com/example/nanosuit/client/NanoSuitModel.java')
W = H = 128

PALETTE = {
    'plate': (52, 57, 66),
    'light': (84, 91, 104),
    'dark': (28, 31, 38),
    'seam': (16, 18, 23),
}
# цвет: (яркий для glow-текстуры, тусклый для основной)
GLOW = {
    'green': ((70, 255, 150), (14, 74, 42)),
    'amber': ((255, 176, 48), (112, 72, 16)),
}

# Центры опорных точек частей в системе модели (для порядка появления деталей при сборке).
PIVOT = {
    'head': (0.0, 0.0, 0.0), 'body': (0.0, 0.0, 0.0),
    'right_arm': (-5.0, 2.0, 0.0), 'left_arm': (5.0, 2.0, 0.0),
    'right_leg': (-1.9, 12.0, 0.0), 'left_leg': (1.9, 12.0, 0.0),
}
PART_OF_VAR = {
    'head': 'head', 'body': 'body', 'rightArm': 'right_arm', 'leftArm': 'left_arm',
    'rightLeg': 'right_leg', 'leftLeg': 'left_leg',
}
# Центры базовых кубов частей относительно опорной точки.
BASE_CENTER = {
    'head': (0.0, -4.0, 0.0), 'body': (0.0, 6.0, 0.0),
    'right_arm': (-1.0, 4.0, 0.0), 'left_arm': (1.0, 4.0, 0.0),
    'right_leg': (0.0, 6.0, 0.0), 'left_leg': (0.0, 6.0, 0.0),
}
# Дуговой реактор на груди: отсюда «растекается» броня при сборке (как у Mark 85).
REACTOR = (0.0, 3.0, -3.1)

rng = random.Random(7)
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


# ---------------------------------------------------------------- базовые части
# Эти UV задаёт ванильная HumanoidModel (текстура 64x32 -> те же пиксели в 128x128).

def paint_base_parts():
    # --- голова (0,0) 8x8x8
    fs = paint_cube(0, 0, 8, 8, 8, 'plate')
    fx, fy, _, _ = fs['front']
    for y in range(fy + 2, fy + 6):  # тёмная полоса под забрало
        for x in range(fx, fx + 8):
            put(base, x, y, shade(PALETTE['dark'], rng.randint(-2, 2)))
    for x in range(fx + 2, fx + 6):  # вентиляция подбородка
        put(base, x, fy + 6, shade(PALETTE['seam'], 0))
    tx, ty, _, _ = fs['top']
    for y in range(ty, ty + 8):  # тёмная дорожка под гребень
        for x in (tx + 3, tx + 4):
            put(base, x, y, shade(PALETTE['dark'], 0))
    for side in ('right', 'left'):  # светящиеся «сенсоры» на висках
        sx, sy, _, _ = fs[side]
        apply_glow(sx + 3, sy + 3, 2, 2, 'full', 'green')
    bx, by, _, _ = fs['back']
    apply_glow(bx + 3, by + 1, 2, 6, 'full', 'green')

    # --- тело (16,16) 8x12x4
    paint_cube(16, 16, 8, 12, 4, 'plate', {
        'right': ('vline', 'green'),
        'left': ('vline', 'green'),
        'back': ('vline', 'green'),
    })

    # --- рука (40,16) 4x12x4 : кольцо на локте
    fs = paint_cube(40, 16, 4, 12, 4, 'plate', tones={'bottom': 'dark'})
    for side in ('right', 'front', 'left', 'back'):
        x0, y0, fw, fh = fs[side]
        for x in range(x0, x0 + fw):
            put(base, x, y0 + 5, shade(PALETTE['dark'], 0))
        apply_glow(x0, y0, fw, fh, 'row4', 'green')

    # --- нога (0,16) 4x12x4 : кольцо на колене
    fs = paint_cube(0, 16, 4, 12, 4, 'plate', tones={'bottom': 'dark'})
    for side in ('right', 'front', 'left', 'back'):
        x0, y0, fw, fh = fs[side]
        for x in range(x0, x0 + fw):
            put(base, x, y0 + 6, shade(PALETTE['dark'], 0))
        apply_glow(x0, y0, fw, fh, 'row5', 'green')
        for y in range(y0 + 10, y0 + 12):  # тёмный «щиколоточный» шов
            for x in range(x0, x0 + fw):
                put(base, x, y, shade(PALETTE['dark'], rng.randint(-2, 2)))


# ---------------------------------------------------------------- 3D-детали
# (часть, имя, (w,h,d), (x,y,z), деформация, тон, свечение, симметрия)
# Координаты - в системе части (как в ванильной модели, y вниз). Для симметричных деталей
# задаётся ПРАВАЯ сторона, левая строится зеркально.
#   sym='arm' : right_arm + left_arm (x отражается)
#   sym='leg' : right_leg + left_leg (x тот же)
#   sym='head': две детали в head (x отражается)
#   sym='body': две детали в body (x отражается)
EXTRA = [
    # ГОЛОВА: шлем со щелью-забралом, гребнем, «ушами», антенной и подбородком
    ('head', 'visor', (8, 2, 1), (-4, -5.5, -5.1), 0.0, 'dark',
     {'front': ('full', 'green'), 'left': ('full', 'green'), 'right': ('full', 'green')}, None),
    ('head', 'crest', (1, 2, 6), (-0.5, -10.5, -3), 0.05, 'plate',
     {'top': ('vline', 'green')}, None),
    ('head', 'cheek', (1, 3, 4), (-5.5, -4.5, -2), 0.05, 'plate',
     {'right': ('hline', 'green')}, 'head'),
    ('head', 'antenna', (1, 4, 1), (2.5, -11.5, 1.5), 0.0, 'dark',
     {'top': ('full', 'amber')}, None),
    ('head', 'chin', (6, 2, 1), (-3, -1.5, -5.1), 0.0, 'dark', {}, None),

    # ТЕЛО: нагрудник с реактором, пресс, пояс, ранец с двигателями
    ('body', 'chest', (8, 5, 1), (-4, 0.5, -3.1), 0.0, 'plate',
     {'front': ('border', 'green')}, None),
    ('body', 'core', (3, 3, 1), (-1.5, 1.5, -3.6), 0.0, 'dark',
     {'front': ('full', 'green')}, None),
    ('body', 'abs', (6, 4, 1), (-3, 6, -2.9), 0.0, 'plate',
     {'front': ('vline', 'green')}, None),
    ('body', 'belt', (10, 2, 6), (-5, 10, -3), 0.0, 'dark',
     {'front': ('hline', 'amber')}, None),
    ('body', 'pack', (8, 8, 3), (-4, 1, 2.3), 0.0, 'plate',
     {'back': ('border', 'green'), 'left': ('vline', 'green'), 'right': ('vline', 'green')}, None),
    ('body', 'thruster', (2, 3, 2), (-3.5, 8, 4.5), 0.0, 'dark',
     {'back': ('full', 'amber'), 'bottom': ('full', 'amber')}, 'body'),

    # РУКИ: наплечник, боковая пластина, наруч, локтевой шип
    ('arm', 'pauldron', (5, 3, 5), (-3.5, -3.2, -2.5), 0.25, 'plate',
     {'top': ('border', 'green')}, 'arm'),
    ('arm', 'sideplate', (1, 4, 4), (-4.3, -2.6, -2), 0.0, 'dark',
     {'right': ('full', 'green')}, 'arm'),
    ('arm', 'gauntlet', (5, 4, 5), (-3.5, 4.5, -2.5), 0.2, 'plate',
     {'front': ('hline', 'green'), 'back': ('hline', 'green'),
      'left': ('hline', 'green'), 'right': ('hline', 'green')}, 'arm'),
    ('arm', 'elbow', (3, 2, 1), (-2.5, 2.6, 2.1), 0.0, 'dark',
     {'back': ('hline', 'green')}, 'arm'),

    # НОГИ: набедренник, наколенник, голень, тяжёлый ботинок
    ('leg', 'thigh', (5, 4, 1), (-2.5, 0.5, -2.8), 0.1, 'plate',
     {'front': ('vline', 'green')}, 'leg'),
    ('leg', 'knee', (5, 3, 2), (-2.5, 4.8, -3.3), 0.1, 'dark',
     {'front': ('full', 'green')}, 'leg'),
    ('leg', 'shin', (5, 3, 1), (-2.5, 8, -2.8), 0.1, 'plate',
     {'front': ('vline', 'green')}, 'leg'),
    ('leg', 'boot', (5, 3, 7), (-2.5, 9.5, -3.5), 0.15, 'dark',
     {'front': ('hline', 'green'), 'left': ('hline', 'green'), 'right': ('hline', 'green')}, 'leg'),
]

_cx, _cy, _rowh = 0, 32, 0  # свободное место начинается ниже ванильных областей (y >= 32)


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


def build_extras():
    lines = []
    pieces = []  # (часть, имя куба, центр в системе модели)
    for part, name, (w, h, d), (x, y, z), deform, tone, glow_spec, sym in EXTRA:
        u, v = alloc(2 * (d + w), d + h)
        paint_cube(u, v, w, h, d, tone, glow_spec)

        def emit(var, cname, bx, mirror):
            m = '.mirror()' if mirror else ''
            lines.append(
                f'        {var}.addOrReplaceChild("{cname}", CubeListBuilder.create().texOffs({u}, {v}){m}'
                f'.addBox({f(bx)}, {f(y)}, {f(z)}, {f(w)}, {f(h)}, {f(d)}, new CubeDeformation({f(deform)})), '
                f'PartPose.ZERO);')
            pname = PART_OF_VAR[var]
            px, py, pz = PIVOT[pname]
            pieces.append((pname, cname, (px + bx + w / 2.0, py + y + h / 2.0, pz + z + d / 2.0)))

        if sym is None:
            emit(part, name, x, False)
        elif sym == 'arm':
            emit('rightArm', name, x, False)
            emit('leftArm', name, -x - w, True)
        elif sym == 'leg':
            emit('rightLeg', name, x, False)
            emit('leftLeg', name, x, True)
        elif sym in ('head', 'body'):
            emit(part, name + '_r', x, False)
            emit(part, name + '_l', -x - w, True)
    return lines, pieces


JAVA_TEMPLATE = '''package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuit;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Робо-экзоскелет: вся броня - обычная гуманоидная модель, раздутая на 0.5, плюс
 * дополнительные кубы (шлем с гребнем, наплечники, ранец, наколенники, ботинки).
 *
 * ФАЙЛ СГЕНЕРИРОВАН скриптом tools/gen_suit.py - правьте скрипт, а не этот файл.
 */
public class NanoSuitModel extends HumanoidModel<AbstractClientPlayer> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NanoSuit.MODID, "nano_suit"), "main");

    public NanoSuitModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.5F), 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightLeg = root.getChild("right_leg");
        PartDefinition leftLeg = root.getChild("left_leg");

%EXTRAS%

        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Деталь костюма и момент её появления при сборке: 0 - у реактора на груди, 1 - самые дальние. */
    public static final class Piece {
        public final String part;
        /** Имя дополнительного куба; null - сам базовый куб части. */
        public final String cube;
        public final float reveal;

        Piece(String part, String cube, float reveal) {
            this.part = part;
            this.cube = cube;
            this.reveal = reveal;
        }
    }

    public static final Piece[] PIECES = {
%PIECES%
    };
}
'''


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


def make_item_icon():
    img = [[(0, 0, 0, 0)] * 16 for _ in range(16)]

    def px(x, y, c):
        img[y][x] = c if len(c) == 4 else c + (255,)

    plate, light, dark = PALETTE['plate'], PALETTE['light'], PALETTE['dark']
    for y in range(3, 14):  # шлем
        for x in range(3, 13):
            d = 0
            if y == 3 or x == 3:
                d = 16
            elif y == 13 or x == 12:
                d = -14
            px(x, y, shade(plate, d))
    for y in (1, 2):  # гребень
        for x in (7, 8):
            px(x, y, shade(dark, 6))
    for x in range(4, 12):  # забрало
        px(x, 6, GLOW['green'][0])
        px(x, 7, GLOW['green'][0])
    px(4, 6, light)
    px(5, 6, (190, 255, 220))
    for y in range(10, 14):  # подбородок
        for x in range(5, 11):
            px(x, y, shade(dark, 4 if (x + y) % 2 else -2))
    for y in (7, 8, 9):  # «уши»
        px(2, y, light)
        px(13, y, light)
    px(2, 8, GLOW['green'][0])
    px(13, 8, GLOW['green'][0])
    px(11, 1, GLOW['amber'][0])  # антенна с янтарным кончиком
    px(11, 2, dark)
    return img


def make_particle():
    """4x4 «пиксель» наночастицы: яркая сердцевина и зелёная кайма."""
    img = [[(0, 0, 0, 0)] * 4 for _ in range(4)]
    for y in range(4):
        for x in range(4):
            inner = 1 <= x <= 2 and 1 <= y <= 2
            img[y][x] = (190, 255, 220, 255) if inner else (50, 210, 110, 255)
    return img


def make_form():
    """
    «Нано-силуэт»: тот же атлас, но все непрозрачные пиксели ярко-зелёные.
    Рисуется аддитивно в момент рождения детали - получается вспышка зелёных наночастиц,
    из которой потом «твердеет» графитовая броня.
    """
    img = [[(0, 0, 0, 0)] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            if base[y][x][3] > 0:
                img[y][x] = (60, 255, 150, 255) if (x + y) % 2 == 0 else (30, 200, 110, 255)
    return img


def piece_lines(pieces):
    """Порядок появления: чем дальше деталь от реактора на груди, тем позже она появляется."""
    items = [(p, None, (PIVOT[p][0] + BASE_CENTER[p][0],
                        PIVOT[p][1] + BASE_CENTER[p][1],
                        PIVOT[p][2] + BASE_CENTER[p][2]))
             for p in ('head', 'body', 'right_arm', 'left_arm', 'right_leg', 'left_leg')]
    items += pieces

    def dist(c):
        return ((c[0] - REACTOR[0]) ** 2 + (c[1] - REACTOR[1]) ** 2 + (c[2] - REACTOR[2]) ** 2) ** 0.5

    far = max(dist(c) for _, _, c in items)
    vals = [(part, cube, dist(c) / far) for part, cube, c in items]

    # Базовый куб части должен появиться не позже её деталей, иначе пластины «повиснут в воздухе».
    earliest = {}
    for part, cube, v in vals:
        earliest[part] = min(earliest.get(part, 1.0), v)
    out = []
    for part, cube, v in vals:
        if cube is None:
            v = max(0.0, earliest[part] - 0.04)
        cube_lit = 'null' if cube is None else '"%s"' % cube
        out.append('        new Piece("%s", %s, %sF),' % (part, cube_lit, round(v, 3)))
    return out


def main():
    paint_base_parts()
    extras, pieces = build_extras()
    write_png(os.path.join(TEX, 'models/nano_suit.png'), base)
    write_png(os.path.join(TEX, 'models/nano_suit_glow.png'), glow)
    write_png(os.path.join(TEX, 'models/nano_suit_form.png'), make_form())
    write_png(os.path.join(TEX, 'item/nano_suit.png'), make_item_icon())
    write_png(os.path.join(TEX, 'particle/nano_pixel.png'), make_particle())
    with open(JAVA, 'w', encoding='utf-8') as fh:
        fh.write(JAVA_TEMPLATE
                 .replace('%EXTRAS%', '\n'.join(extras))
                 .replace('%PIECES%', '\n'.join(piece_lines(pieces))))
    print('ok: %d extra cubes, atlas used up to y=%d' % (len(extras), _cy + _rowh))


if __name__ == '__main__':
    main()
