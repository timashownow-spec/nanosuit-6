package com.example.nanosuit.client;

import com.example.nanosuit.CannonLogic;
import com.example.nanosuit.NanoSuit;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Наночастицы сборки в стиле Mark 85: потоки зелёных пикселей вытекают из дугового реактора
 * на груди и растекаются по телу к «фронту» сборки; при разборке движутся обратно в реактор.
 */
public final class NanoEffects {
    /** За сколько тиков частица пролетает свой путь. */
    private static final double TRAVEL_TICKS = 12.0;

    /** Реактор на груди: {влево, вверх, вперёд} в блоках от ног игрока ростом 1.8. */
    private static final float[] CORE = {0.0F, 1.12F, 0.22F};

    /** Точки тела, по которым растекаются наночастицы: {влево, вверх, вперёд}. */
    private static final float[][] BODY_POINTS = buildPoints();
    /** Удалённость каждой точки от реактора, 0..1 (как порядок появления деталей в модели). */
    private static final float[] FRACTION = new float[BODY_POINTS.length];

    static {
        float far = 0.0F;
        for (float[] pt : BODY_POINTS) far = Math.max(far, distance(pt, CORE));
        for (int i = 0; i < BODY_POINTS.length; i++) FRACTION[i] = distance(BODY_POINTS[i], CORE) / far;
    }

    private NanoEffects() {}

    private static float[][] buildPoints() {
        float[][] half = {
                {0.00F, 1.78F, 0.00F}, {0.00F, 1.62F, 0.18F},                    // голова (по центру)
                {0.00F, 1.00F, 0.20F}, {0.00F, 0.85F, -0.20F},                   // торс (по центру)
                {0.30F, 1.40F, 0.00F}, {0.55F, 1.20F, 0.00F},                    // плечо, предплечье
                {0.58F, 0.85F, 0.05F}, {0.58F, 0.60F, 0.08F},                    // кисть
                {0.15F, 0.75F, 0.00F}, {0.12F, 0.50F, 0.05F},                    // бедро
                {0.12F, 0.25F, 0.05F}, {0.12F, 0.05F, 0.12F},                    // голень, стопа
        };
        float[][] all = new float[half.length * 2][];
        for (int i = 0; i < half.length; i++) {
            all[i * 2] = half[i];
            all[i * 2 + 1] = new float[]{-half[i][0], half[i][1], half[i][2]};
        }
        return all;
    }

    private static float distance(float[] a, float[] b) {
        float dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * @param assembling true - частицы вытекают из реактора к телу; false - возвращаются в реактор
     * @param progress   0..1, насколько костюм собран; по нему «фронт» уходит от груди к рукам, голове и ногам
     */
    public static void spawn(ClientLevel level, Player p, boolean assembling, float progress) {
        spawn(level, p, assembling, progress, NanoSuit.NANO_PARTICLE.get(), 1.0, 0);
    }

    /** Снятие/надевание маски: частицы стекают с лица назад и вверх (и обратно при надевании). */
    public static void spawnMask(ClientLevel level, Player p, boolean removing, float progress, boolean mech) {
        RandomSource r = level.getRandom();
        double yaw = Math.toRadians(p.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double k = p.getBbHeight() / 1.8;
        ParticleOptions type = mech ? NanoSuit.MECH_PARTICLE.get() : NanoSuit.NANO_PARTICLE.get();
        double spread = mech ? 0.38 : 0.2;
        double fwd = mech ? 0.55 : 0.12;
        double up = mech ? 1.62 : 1.62;
        for (int i = 0; i < 9; i++) {
            double ox = (r.nextDouble() - 0.5) * 2.0 * spread;
            double oy = (r.nextDouble() - 0.5) * 2.0 * spread;
            double oz = (r.nextDouble() - 0.5) * 2.0 * spread;
            double lx = Math.cos(yaw), lz = Math.sin(yaw);
            double face = fwd + 0.18;
            double sx = p.getX() + (lx * ox + fx * face) * k, sy = p.getY() + (up + oy) * k;
            double sz = p.getZ() + (lz * ox + fz * face) * k;
            double tx = p.getX() + (lx * ox - fx * 0.25) * k, ty = p.getY() + (up + 0.35 + oy) * k;
            double tz = p.getZ() + (lz * ox - fz * 0.25) * k;
            if (removing) {
                level.addParticle(type, sx, sy, sz, (tx - sx) / 12.0, (ty - sy) / 12.0, (tz - sz) / 12.0);
            } else {
                level.addParticle(type, tx, ty, tz, (sx - tx) / 12.0, (sy - ty) / 12.0, (sz - tz) / 12.0);
            }
        }
    }

    /** Сборка меха-брони: синие частицы, область шире тела, поток плотнее. */
    public static void spawnMech(ClientLevel level, Player p, boolean assembling, float progress) {
        spawn(level, p, assembling, progress, NanoSuit.MECH_PARTICLE.get(), 1.25, 10);
        RandomSource r = level.getRandom();
        double[] core = {p.getX(), p.getY() + 1.12 * p.getBbHeight() / 1.8, p.getZ()};
        if (progress < 0.95F && r.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, core[0] + (r.nextDouble() - 0.5) * 0.9,
                    core[1] + (r.nextDouble() - 0.5) * 1.6, core[2] + (r.nextDouble() - 0.5) * 0.9, 0.0, 0.0, 0.0);
        }
    }

    private static void spawn(ClientLevel level, Player p, boolean assembling, float progress,
                              ParticleOptions type, double scale, int boost) {
        RandomSource r = level.getRandom();
        double yaw = Math.toRadians(p.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);   // вперёд
        double lx = Math.cos(yaw), lz = Math.sin(yaw);    // влево
        double k = p.getBbHeight() / 1.8;

        double[] core = world(p, lx, lz, fx, fz, k, CORE);

        // «активный» пояс удалённости от реактора: совпадает с тем, какие детали сейчас рождаются
        float lo = (progress - 0.3F) / 0.7F - 0.1F;
        float hi = progress / 0.7F + 0.05F;

        // в самом начале сборки - яркий выброс из реактора
        int flows = (assembling && progress < 0.08F ? 16 : 7) + boost;
        for (int i = 0; i < flows; i++) {
            float[] pt = pick(r, lo, hi);
            double[] target = world(p, lx, lz, fx, fz, k * scale, pt);
            target[0] += (r.nextDouble() - 0.5) * 0.14;
            target[1] += (r.nextDouble() - 0.5) * 0.14;
            target[2] += (r.nextDouble() - 0.5) * 0.14;

            if (assembling) {
                level.addParticle(type, core[0], core[1], core[2],
                        (target[0] - core[0]) / TRAVEL_TICKS,
                        (target[1] - core[1]) / TRAVEL_TICKS,
                        (target[2] - core[2]) / TRAVEL_TICKS);
            } else {
                level.addParticle(type, target[0], target[1], target[2],
                        (core[0] - target[0]) / TRAVEL_TICKS,
                        (core[1] - target[1]) / TRAVEL_TICKS,
                        (core[2] - target[2]) / TRAVEL_TICKS);
            }
        }

        // искры вокруг самого реактора
        for (int i = 0; i < 2; i++) {
            level.addParticle(type, core[0], core[1], core[2],
                    (r.nextDouble() - 0.5) * 0.08, (r.nextDouble() - 0.5) * 0.08, (r.nextDouble() - 0.5) * 0.08);
        }
    }

    /**
     * Рука-пушка собирается из наночастиц: поток течёт от плеча вдоль руки к дульному срезу
     * (выдвижение) или обратно в плечо (убирание). Фронт потока идёт вместе с прогрессом.
     */
    public static void spawnCannon(ClientLevel level, Player p, boolean deploying, float progress) {
        RandomSource r = level.getRandom();
        Vec3 shoulder = CannonLogic.shoulder(p);
        Vec3 muzzle = CannonLogic.muzzle(p);
        double travel = 10.0;
        for (int i = 0; i < 7; i++) {
            Vec3 on = shoulder.lerp(muzzle, r.nextDouble() * Math.max(0.05, progress));
            Vec3 off = on.add((r.nextDouble() - 0.5) * 0.8, (r.nextDouble() - 0.5) * 0.8, (r.nextDouble() - 0.5) * 0.8);
            if (deploying) {
                level.addParticle(NanoSuit.NANO_PARTICLE.get(), off.x, off.y, off.z,
                        (on.x - off.x) / travel, (on.y - off.y) / travel, (on.z - off.z) / travel);
            } else {
                level.addParticle(NanoSuit.NANO_PARTICLE.get(), on.x, on.y, on.z,
                        (shoulder.x - on.x) / travel, (shoulder.y - on.y) / travel, (shoulder.z - on.z) / travel);
            }
        }
    }

    /** Редкие искры у дульного среза выдвинутой пушки. */
    public static void spawnCannonIdle(ClientLevel level, Player p) {
        RandomSource r = level.getRandom();
        Vec3 m = CannonLogic.muzzle(p);
        level.addParticle(NanoSuit.NANO_PARTICLE.get(), m.x, m.y, m.z,
                (r.nextDouble() - 0.5) * 0.05, (r.nextDouble() - 0.5) * 0.05, (r.nextDouble() - 0.5) * 0.05);
    }

    /** Вживление чипа: зелёные частицы стягиваются к порту на верхней части спины. */
    public static void spawnImplant(ClientLevel level, Player p) {
        RandomSource r = level.getRandom();
        double yaw = Math.toRadians(p.yBodyRot);
        double bx = Math.sin(yaw), bz = -Math.cos(yaw); // назад от игрока
        double k = p.getBbHeight() / 1.8;
        double px = p.getX() + bx * 0.22 * k;
        double py = p.getY() + 1.32 * k;
        double pz = p.getZ() + bz * 0.22 * k;
        for (int i = 0; i < 2; i++) {
            double ox = px + (r.nextDouble() - 0.5) * 0.7 + bx * 0.3;
            double oy = py + (r.nextDouble() - 0.5) * 0.7;
            double oz = pz + (r.nextDouble() - 0.5) * 0.7 + bz * 0.3;
            level.addParticle(NanoSuit.NANO_PARTICLE.get(), ox, oy, oz,
                    (px - ox) / 12.0, (py - oy) / 12.0, (pz - oz) / 12.0);
        }
    }

    /** Случайная точка тела, чья удалённость от реактора попадает в [lo, hi]; если таких нет - любая. */
    private static float[] pick(RandomSource r, float lo, float hi) {
        for (int attempt = 0; attempt < 10; attempt++) {
            int i = r.nextInt(BODY_POINTS.length);
            if (FRACTION[i] >= lo && FRACTION[i] <= hi) return BODY_POINTS[i];
        }
        return BODY_POINTS[r.nextInt(BODY_POINTS.length)];
    }

    private static double[] world(Player p, double lx, double lz, double fx, double fz, double k, float[] local) {
        return new double[]{
                p.getX() + (lx * local[0] + fx * local[2]) * k,
                p.getY() + local[1] * k,
                p.getZ() + (lz * local[0] + fz * local[2]) * k
        };
    }
}
