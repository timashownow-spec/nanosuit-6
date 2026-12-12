package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import com.example.nanosuit.NanoData;
import com.example.nanosuit.NanoSuit;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Эффекты полёта: реактивные струи из ступней и из ранца на спине, ударная волна на земле при взлёте
 * и вблизи неё, наклон тела вперёд при скорости, а также эффекты режимов «водное скольжение» и «жаростойкость».
 */
public final class FlightFx {
    /** Высота точки вращения (бёдра), вокруг неё наклоняется тело. */
    public static final float PIVOT = 0.9F;
    private static final float MAX_LEAN_DEG = 60.0F;

    private static final Map<UUID, Float> LEAN = new ConcurrentHashMap<>();

    private FlightFx() {}

    /** Горизонтальная скорость по смещению за тик (работает и для чужих игроков). */
    private static double speed(Player p) {
        return Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
    }

    /** Текущий наклон тела вперёд, градусы (для эффектов). */
    public static float leanDeg(UUID id) {
        return LEAN.getOrDefault(id, 0.0F);
    }

    /** Плавно обновляет и возвращает наклон; вызывается каждый кадр из рендера. */
    public static float updateLean(Player p) {
        UUID id = p.getUUID();
        boolean fly = ClientState.isFlying(id);
        float target = fly ? (float) Math.min(MAX_LEAN_DEG, 4.0 + speed(p) * 75.0) : 0.0F;
        float cur = LEAN.getOrDefault(id, 0.0F);
        cur += (target - cur) * 0.12F;
        if (!fly && cur < 0.3F) {
            LEAN.remove(id);
            return 0.0F;
        }
        LEAN.put(id, cur);
        return cur;
    }

    public static void clear() {
        LEAN.clear();
    }

    /** Эффекты полёта одного игрока за тик. */
    public static void flight(ClientLevel level, Player p) {
        UUID id = p.getUUID();
        RandomSource r = level.getRandom();
        float fprog = ClientState.flightProgress(id);
        boolean flying = ClientState.isFlying(id);
        double sp = speed(p);
        float thrust = (float) Mth.clamp(sp / 0.9, 0.0, 1.0);
        if (!flying) thrust = 0.0F;          // посадка: двигатели затухают
        boolean taking = flying && fprog < 1.0F;
        boolean landing = !flying;
        float power = landing ? 0.5F : taking ? 1.0F : 0.55F + 0.45F * thrust;

        double yaw = Math.toRadians(p.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);   // вперёд
        double lx = Math.cos(yaw), lz = Math.sin(yaw);    // влево
        double k = p.getBbHeight() / 1.8;
        double th = Math.toRadians(leanDeg(id));
        double sin = Math.sin(th), cos = Math.cos(th);

        // оси тела с учётом наклона: вверх = (вперёд sin, вверх cos), вперёд = (cos, -sin)
        // --- ступни: струя вниз вдоль оси тела
        for (int side = -1; side <= 1; side += 2) {
            double dy = (0.06 - PIVOT), fwd = 0.0;
            double nf = fwd * cos + dy * sin;
            double ny = PIVOT + dy * cos - fwd * sin;
            jet(level, r, p, lx, lz, fx, fz, k, side * 0.13, ny, nf, -sin, -cos, power, 1.0F);
        }
        // --- ранец: две форсунки на спине, струя вниз и назад
        for (int side = -1; side <= 1; side += 2) {
            double dy = 1.2 - PIVOT, fwd = -0.28;
            double nf = fwd * cos + dy * sin;
            double ny = PIVOT + dy * cos - fwd * sin;
            double dirF = -sin * 0.75 - cos * 0.45;
            double dirY = -cos * 0.75 + sin * 0.45;
            jet(level, r, p, lx, lz, fx, fz, k, side * 0.15, ny, nf, dirF, dirY, power, 1.25F);
        }

        // --- взлёт: яркая вспышка и кольцо частиц на земле; при посадке то же, но слабее
        if (taking || landing) {
            groundRing(level, r, p, 6 + (int) (8 * (taking ? 1.0F - fprog : 1.0F - 0.0F) ), 0.16);
        } else if (p.tickCount % 2 == 0) {
            groundRing(level, r, p, 3, 0.10);
        }
    }

    /** Одна реактивная струя: зелёные нано-пиксели + белая «искра» двигателя. */
    private static void jet(ClientLevel level, RandomSource r, Player p, double lx, double lz, double fx, double fz,
                            double k, double side, double y, double fwd, double dirF, double dirY,
                            float power, float width) {
        double x = p.getX() + (lx * side + fx * fwd) * k;
        double yy = p.getY() + y * k;
        double z = p.getZ() + (lz * side + fz * fwd) * k;
        double vx = (fx * dirF) * (0.05 + 0.13 * power);
        double vy = dirY * (0.05 + 0.13 * power);
        double vz = (fz * dirF) * (0.05 + 0.13 * power);
        int n = 2 + (int) (power * 3.0F);
        for (int i = 0; i < n; i++) {
            double j = 0.025 * width;
            level.addParticle(NanoSuit.NANO_PARTICLE.get(), x, yy, z,
                    vx + (r.nextDouble() - 0.5) * j, vy + (r.nextDouble() - 0.5) * j, vz + (r.nextDouble() - 0.5) * j);
        }
        if (p.tickCount % 2 == 0) {
            level.addParticle(ParticleTypes.END_ROD, x, yy, z, vx * 1.4, vy * 1.4, vz * 1.4);
        }
    }

    /** Если земля близко под игроком - струи расходятся по ней кольцом (сильнее, чем ближе земля). */
    private static void groundRing(ClientLevel level, RandomSource r, Player p, int count, double speed) {
        Vec3 from = p.position().add(0.0, 0.2, 0.0);
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(0.0, -5.0, 0.0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        double gy = hit.getLocation().y + 0.05;
        double near = 1.0 - Mth.clamp((from.y - gy) / 5.0, 0.0, 1.0);
        int n = Math.max(1, (int) (count * near));
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double dx = Math.cos(a), dz = Math.sin(a);
            level.addParticle(NanoSuit.NANO_PARTICLE.get(), p.getX() + dx * 0.3, gy, p.getZ() + dz * 0.3,
                    dx * speed, 0.01, dz * speed);
            if (r.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.CLOUD, p.getX() + dx * 0.3, gy, p.getZ() + dz * 0.3,
                        dx * speed * 0.7, 0.02, dz * speed * 0.7);
            }
        }
    }

    /** Эффекты режима в жидкости: вихрь наночастиц вокруг тела, пузыри или языки пламени. */
    public static void mode(ClientLevel level, Player p, int mode) {
        UUID id = p.getUUID();
        RandomSource r = level.getRandom();
        boolean lava = mode == NanoData.MODE_LAVA;
        double k = p.getBbHeight() / 1.8;

        // вихрь наночастиц вокруг тела
        double a0 = p.tickCount * 0.45;
        for (int i = 0; i < 3; i++) {
            double a = a0 + i * (Math.PI * 2.0 / 3.0);
            double h = ((p.tickCount * 0.05 + i * 0.33) % 1.0) * 1.7 * k;
            double rad = 0.55;
            double x = p.getX() + Math.cos(a) * rad, z = p.getZ() + Math.sin(a) * rad;
            level.addParticle(NanoSuit.NANO_PARTICLE.get(), x, p.getY() + h, z,
                    -Math.sin(a) * 0.04, 0.0, Math.cos(a) * 0.04);
        }
        // пузыри (вода) или языки пламени (лава) по ходу движения
        double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
        for (int i = 0; i < 2; i++) {
            double x = p.getX() + (r.nextDouble() - 0.5) * 0.7;
            double y = p.getY() + r.nextDouble() * 1.7 * k;
            double z = p.getZ() + (r.nextDouble() - 0.5) * 0.7;
            if (lava) {
                level.addParticle(ParticleTypes.FLAME, x, y, z, -dx * 0.3, 0.04, -dz * 0.3);
            } else {
                level.addParticle(ParticleTypes.BUBBLE, x, y, z, -dx * 0.5, 0.06, -dz * 0.5);
            }
        }
        // вспышка при включении: расходящееся кольцо
        if (ClientState.modeAgeMs(id) < 700L) {
            for (int i = 0; i < 10; i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                level.addParticle(NanoSuit.NANO_PARTICLE.get(), p.getX(), p.getY() + 0.9 * k, p.getZ(),
                        Math.cos(a) * 0.18, (r.nextDouble() - 0.5) * 0.06, Math.sin(a) * 0.18);
            }
        }
    }
}
