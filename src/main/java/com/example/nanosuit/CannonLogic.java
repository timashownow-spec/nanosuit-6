package com.example.nanosuit;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Рука-пушка: геометрия (общая для клиента и сервера) и стрельба нано-плазмой (только сервер). */
public final class CannonLogic {
    public static final int COOLDOWN_TICKS = 12;
    /** Перезарядка плечевых стволов меха, тиков. */
    public static final int MECH_COOLDOWN_TICKS = 5;
    private static final float MECH_DAMAGE = 5.0F;
    private static final double RANGE = 48.0;
    private static final float DAMAGE = 6.0F;

    private static final Map<UUID, Long> LAST_SHOT = new HashMap<>();
    private static final Map<UUID, Integer> SHOTS = new HashMap<>();

    private CannonLogic() {}

    /** Плечо правой руки в мире. */
    public static Vec3 shoulder(Player p) {
        double yaw = Math.toRadians(p.yBodyRot);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw); // вправо от игрока
        double k = p.getBbHeight() / 1.8;
        double h = p.isCrouching() ? 1.18 : 1.38;
        return new Vec3(p.getX() + rx * 0.31 * k, p.getY() + h * k, p.getZ() + rz * 0.31 * k);
    }

    /** Дульный срез пушки: рука смотрит туда же, куда игрок, а пушка вытянута на ~1.75 блока от плеча. */
    public static Vec3 muzzle(Player p) {
        return shoulder(p).add(p.getLookAngle().scale(1.75));
    }

    /**
     * Дульный срез ствола меха: side 0 - правый, 1 - левый. Стволы стоят на плечах корпуса
     * (0.56 вбок, 1.79 вверх, 0.49 вперёд), ствол длиной ~1.3 блока смотрит по линии взгляда.
     */
    public static Vec3 mechMuzzle(Player p, int side) {
        double yaw = Math.toRadians(p.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double lat = side == 0 ? 0.56 : -0.56;
        Vec3 pivot = new Vec3(p.getX() + rx * lat + fx * 0.49, p.getY() + 1.79, p.getZ() + rz * lat + fz * 0.49);
        return pivot.add(p.getLookAngle().scale(1.3));
    }

    public static void forget(UUID id) {
        SHOTS.remove(id);
        LAST_SHOT.remove(id);
    }

    /** Выстрел нано-плазмой: мгновенный луч до первого блока или существа. */
    public static void fire(ServerPlayer p) {
        if (!NanoData.isActive(p) || !NanoData.isCannon(p) || !(p.level() instanceof ServerLevel level)) return;

        long now = level.getGameTime();
        boolean mech = NanoData.isMech(p);
        if (mech && now < NanoData.getMechBusy(p)) return; // мех ещё собирается
        Long last = LAST_SHOT.get(p.getUUID());
        if (last != null && now - last < (mech ? MECH_COOLDOWN_TICKS : COOLDOWN_TICKS)) return;
        LAST_SHOT.put(p.getUUID(), now);
        int side = 0;
        if (mech) {
            int n = SHOTS.merge(p.getUUID(), 1, Integer::sum);
            side = (n - 1) & 1; // стволы стреляют по очереди
        }
        ParticleOptions trail = mech ? NanoSuit.MECH_PARTICLE.get() : NanoSuit.NANO_PARTICLE.get();

        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(RANGE));

        BlockHitResult block = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 hit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();

        AABB box = p.getBoundingBox().expandTowards(look.scale(RANGE)).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, p, eye, hit, box,
                e -> !e.isSpectator() && e.isPickable() && e != p);
        if (entityHit != null) {
            Entity victim = entityHit.getEntity();
            hit = entityHit.getLocation();
            victim.hurt(p.damageSources().playerAttack(p), mech ? MECH_DAMAGE : DAMAGE);
        }

        // след из наночастиц от дульного среза до точки попадания
        Vec3 from = mech ? mechMuzzle(p, side) : muzzle(p);
        Vec3 delta = hit.subtract(from);
        double dist = delta.length();
        if (dist > 0.1) {
            Vec3 step = delta.normalize().scale(0.5);
            int n = (int) Math.min(100, dist / 0.5);
            for (int i = 0; i <= n; i++) {
                Vec3 pt = from.add(step.scale(i));
                level.sendParticles(trail, pt.x, pt.y, pt.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        level.sendParticles(trail, from.x, from.y, from.z, 10, 0.12, 0.12, 0.12, 0.06);
        level.sendParticles(trail, hit.x, hit.y, hit.z, 16, 0.25, 0.25, 0.25, 0.08);

        if (mech) {
            // вспышка и дымок у дульного среза, глухой выстрел
            level.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 4, 0.06, 0.06, 0.06, 0.02);
            level.sendParticles(ParticleTypes.SMOKE, from.x, from.y, from.z, 3, 0.08, 0.08, 0.08, 0.01);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIRECHARGE_USE,
                    SoundSource.PLAYERS, 0.9F, 1.3F);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.DISPENSER_LAUNCH,
                    SoundSource.PLAYERS, 0.8F, 0.8F);
        } else {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLAZE_SHOOT,
                    SoundSource.PLAYERS, 0.7F, 1.7F);
        }
        level.playSound(null, hit.x, hit.y, hit.z, SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.9F, 0.8F);
    }
}
