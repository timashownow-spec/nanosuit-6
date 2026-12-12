package com.example.nanosuit;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Меха-броня («усиленные пластины»): надевается с дугового реактора за 5 секунд (клавиша B).
 * Пока идёт сборка, игрок неподвижен (это держит клиент), а сервер даёт ему неуязвимость.
 */
public final class MechLogic {
    /** Длительность сборки, тиков (5 секунд). */
    public static final int ASSEMBLE_TICKS = 100;

    private MechLogic() {}

    public static void toggle(ServerPlayer p) {
        if (!NanoData.isActive(p) || !NanoData.hasSuit(p)) {
            p.displayClientMessage(Component.translatable("msg.nanosuit.mech.offline"), true);
            return;
        }
        long now = p.level().getGameTime();
        if (now < NanoData.getMechBusy(p)) {
            p.displayClientMessage(Component.translatable("msg.nanosuit.mech.wait"), true);
            return;
        }
        boolean on = !NanoData.isMech(p);
        if (on) {
            if (NanoData.isFlight(p)) {
                p.displayClientMessage(Component.translatable("msg.nanosuit.mech.flying"), true);
                return;
            }
            if (p.isInWater() || p.isInLava()) {
                p.displayClientMessage(Component.translatable("msg.nanosuit.mech.liquid"), true);
                return;
            }
            NanoData.setMechBusy(p, now + ASSEMBLE_TICKS);
            NanoData.setCannon(p, false);
            // на время сборки - полная защита от урона
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ASSEMBLE_TICKS + 10, 4, true, false, false));
            p.displayClientMessage(Component.translatable("msg.nanosuit.mech.assembling"), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.6F);
        } else {
            p.displayClientMessage(Component.translatable("msg.nanosuit.mech.off"), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
        NanoData.setMech(p, on);
        SuitEffects.apply(p, true);
        NetworkHandler.syncAnimated(p);
    }
}
