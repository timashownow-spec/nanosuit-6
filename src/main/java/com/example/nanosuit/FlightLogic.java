package com.example.nanosuit;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Реактивный полёт костюма и особые режимы в жидкостях.
 * <ul>
 *   <li>Полёт (клавиша R) использует обычные способности игрока (mayfly/flying), поэтому сервер не кикает за
 *   «полёт»; после посадки способности возвращаются.</li>
 *   <li>В воде или лаве полёт отключается, а вместо него на короткое время включается режим
 *   «водного скольжения» (дыхание под водой + ускорение пловца) или «жаростойкости» (защита от огня и лавы).
 *   Потом режим гаснет и несколько секунд перезаряжается.</li>
 * </ul>
 */
public final class FlightLogic {
    /** Сколько длится режим в жидкости, тиков (10 секунд). */
    public static final int MODE_TICKS = 200;
    /** Перезарядка после исчерпания режима, тиков. */
    public static final int COOLDOWN_TICKS = 160;
    /** Сколько режим держится после выхода из жидкости, тиков. */
    private static final int GRACE_TICKS = 30;
    /** После взлёта автопосадка не срабатывает столько тиков. */
    private static final int TAKEOFF_GRACE = 15;
    private static final float FLY_SPEED = 0.075F;
    private static final float VANILLA_FLY_SPEED = 0.05F;

    private FlightLogic() {}

    /** Креатив и наблюдатель управляют полётом сами - их способности не трогаем. */
    private static boolean manual(Player p) {
        return p.isCreative() || p.isSpectator();
    }

    /** Клавиша R. */
    public static void toggle(ServerPlayer p) {
        if (NanoData.isFlight(p)) {
            stop(p, true);
            p.displayClientMessage(Component.translatable("msg.nanosuit.flight.off"), true);
            sound(p, SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.7F);
            NetworkHandler.syncAnimated(p);
            return;
        }
        if (!NanoData.isActive(p) || !NanoData.hasSuit(p)) {
            p.displayClientMessage(Component.translatable("msg.nanosuit.flight.offline"), true);
            return;
        }
        if (NanoData.isMech(p)) {
            p.displayClientMessage(Component.translatable("msg.nanosuit.flight.mech"), true);
            return;
        }
        if (p.isInWater() || p.isInLava() || NanoData.getMode(p) != NanoData.MODE_NONE) {
            p.displayClientMessage(Component.translatable("msg.nanosuit.flight.liquid"), true);
            return;
        }
        start(p);
    }

    private static void start(ServerPlayer p) {
        NanoData.setFlight(p, true);
        NanoData.setFlightAt(p, p.level().getGameTime());
        if (!manual(p)) {
            Abilities a = p.getAbilities();
            a.mayfly = true;
            a.flying = true;
            a.setFlyingSpeed(FLY_SPEED);
            p.onUpdateAbilities();
        }
        // толчок вверх: игрок отрывается от земли вместе с реактивной вспышкой
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, Math.max(v.y, 0.0D) + 0.5D, v.z);
        p.hurtMarked = true;
        p.fallDistance = 0.0F;
        p.displayClientMessage(Component.translatable("msg.nanosuit.flight.on"), true);
        sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.9F, 0.9F);
        sound(p, SoundEvents.BEACON_ACTIVATE, 0.7F, 1.9F);
        NetworkHandler.syncAnimated(p);
    }

    /** Выключает полёт (без синхронизации). soft - мягкое приземление (медленное падение несколько секунд). */
    private static void stop(ServerPlayer p, boolean soft) {
        boolean was = NanoData.isFlight(p);
        NanoData.setFlight(p, false);
        if (!was || manual(p)) return;
        Abilities a = p.getAbilities();
        a.mayfly = false;
        a.flying = false;
        a.setFlyingSpeed(VANILLA_FLY_SPEED);
        p.onUpdateAbilities();
        p.fallDistance = 0.0F;
        if (soft) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false, false));
        }
    }

    /** Полностью гасит полёт и режим (костюм выключен, чип извлечён, выход из игры, смерть). Синхронизацию делает вызывающий. */
    public static void shutdown(ServerPlayer p) {
        stop(p, true);
        int mode = NanoData.getMode(p);
        if (mode != NanoData.MODE_NONE) {
            NanoData.setMode(p, NanoData.MODE_NONE);
            clearEffects(p, mode);
        }
    }

    /** Каждый тик на сервере. */
    public static void tick(ServerPlayer p) {
        boolean flight = NanoData.isFlight(p);
        int mode = NanoData.getMode(p);
        boolean ok = NanoData.isActive(p) && NanoData.hasSuit(p);
        if (!ok) {
            if (flight || mode != NanoData.MODE_NONE) {
                shutdown(p);
                NetworkHandler.sync(p);
            }
            return;
        }

        long now = p.level().getGameTime();
        int want = p.isInLava() ? NanoData.MODE_LAVA : p.isInWater() ? NanoData.MODE_WATER : NanoData.MODE_NONE;

        // в жидкости полёт отключается
        boolean cut = false;
        if (flight && want != NanoData.MODE_NONE) {
            stop(p, false);
            flight = false;
            cut = true;
        }

        boolean synced = false;
        if (want != NanoData.MODE_NONE && mode != want && (mode != NanoData.MODE_NONE || now >= NanoData.getModeCd(p))) {
            startMode(p, want, now, cut);
            mode = want;
            synced = true;
        } else if (want != NanoData.MODE_NONE && mode == want) {
            NanoData.setModeSeen(p, now);
        }
        if (cut && !synced) {
            p.displayClientMessage(Component.translatable("msg.nanosuit.flight.liquid"), true);
            NetworkHandler.syncAnimated(p);
        }

        if (mode != NanoData.MODE_NONE) {
            if (now >= NanoData.getModeEnd(p)) {
                endMode(p, now, true);
            } else if (now - NanoData.getModeSeen(p) > GRACE_TICKS) {
                endMode(p, now, false);
            } else if (now % 10 == 0) {
                applyEffects(p, mode);
            }
        }

        if (flight && !manual(p)) {
            Abilities a = p.getAbilities();
            if (!a.mayfly) { // кто-то сбросил способности - возвращаем
                a.mayfly = true;
                a.setFlyingSpeed(FLY_SPEED);
                p.onUpdateAbilities();
            }
            // игрок приземлился и больше не летит - автопосадка
            if (!a.flying && p.onGround() && now - NanoData.getFlightAt(p) > TAKEOFF_GRACE) {
                stop(p, false);
                p.displayClientMessage(Component.translatable("msg.nanosuit.flight.landed"), true);
                NetworkHandler.syncAnimated(p);
            }
        }
    }

    private static void startMode(ServerPlayer p, int mode, long now, boolean cutFlight) {
        NanoData.setMode(p, mode);
        NanoData.setModeEnd(p, now + MODE_TICKS);
        NanoData.setModeSeen(p, now);
        applyEffects(p, mode);
        boolean lava = mode == NanoData.MODE_LAVA;
        String key = "msg.nanosuit.mode." + (lava ? "lava" : "water") + (cutFlight ? ".cut" : "");
        p.displayClientMessage(Component.translatable(key), true);
        sound(p, lava ? SoundEvents.LAVA_EXTINGUISH : SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.8F, lava ? 1.2F : 1.4F);
        sound(p, SoundEvents.BEACON_POWER_SELECT, 0.6F, 1.6F);
        NetworkHandler.syncAnimated(p);
    }

    private static void endMode(ServerPlayer p, long now, boolean exhausted) {
        int mode = NanoData.getMode(p);
        NanoData.setMode(p, NanoData.MODE_NONE);
        NanoData.setModeCd(p, now + (exhausted ? COOLDOWN_TICKS : 60));
        clearEffects(p, mode);
        p.displayClientMessage(Component.translatable(exhausted
                ? "msg.nanosuit.mode.exhausted" : "msg.nanosuit.mode.end"), true);
        sound(p, SoundEvents.BEACON_DEACTIVATE, 0.7F, 1.4F);
        NetworkHandler.sync(p);
    }

    private static void applyEffects(ServerPlayer p, int mode) {
        if (mode == NanoData.MODE_WATER) {
            p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 30, 0, true, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 30, 0, true, false, false));
        } else if (mode == NanoData.MODE_LAVA) {
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30, 0, true, false, false));
            p.clearFire();
        }
    }

    private static void clearEffects(ServerPlayer p, int mode) {
        if (mode == NanoData.MODE_WATER) {
            drop(p, MobEffects.DOLPHINS_GRACE);
            drop(p, MobEffects.WATER_BREATHING);
        } else if (mode == NanoData.MODE_LAVA) {
            drop(p, MobEffects.FIRE_RESISTANCE);
        }
    }

    /** Снимает только наш короткий скрытый эффект, настоящие эффекты игрока не трогает. */
    private static void drop(ServerPlayer p, MobEffect effect) {
        MobEffectInstance i = p.getEffect(effect);
        if (i != null && i.isAmbient() && !i.isVisible() && i.getDuration() <= 30) p.removeEffect(effect);
    }

    private static void sound(ServerPlayer p, SoundEvent s, float vol, float pitch) {
        p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, vol, pitch);
    }
}
