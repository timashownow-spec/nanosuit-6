package com.example.nanosuit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.UUID;

/** Бонусы костюма (атрибуты) и поддержание состояния. */
public class SuitEffects {
    private static final UUID ARMOR_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0001");
    private static final UUID TOUGH_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0002");
    private static final UUID SPEED_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0003");
    private static final UUID KB_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0004");

    private static final UUID MECH_ARMOR_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0005");
    private static final UUID MECH_TOUGH_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0006");
    private static final UUID MECH_KB_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0007");
    private static final UUID MECH_SPEED_ID = UUID.fromString("5b0a7e3c-1f4d-4c2a-9a55-1d2e7c0b0008");

    public static void apply(Player p, boolean on) {
        if (!on && NanoData.isMech(p)) NanoData.setMech(p, false); // нет костюма - нет и меха
        if (!on && NanoData.isMask(p)) NanoData.setMask(p, false);
        boolean mech = on && NanoData.isMech(p);
        mod(p, Attributes.ARMOR, MECH_ARMOR_ID, 8.0, AttributeModifier.Operation.ADDITION, mech);
        mod(p, Attributes.ARMOR_TOUGHNESS, MECH_TOUGH_ID, 4.0, AttributeModifier.Operation.ADDITION, mech);
        mod(p, Attributes.KNOCKBACK_RESISTANCE, MECH_KB_ID, 0.4, AttributeModifier.Operation.ADDITION, mech);
        mod(p, Attributes.MOVEMENT_SPEED, MECH_SPEED_ID, -0.12, AttributeModifier.Operation.MULTIPLY_TOTAL, mech);
        mod(p, Attributes.ARMOR, ARMOR_ID, 12.0, AttributeModifier.Operation.ADDITION, on);
        mod(p, Attributes.ARMOR_TOUGHNESS, TOUGH_ID, 4.0, AttributeModifier.Operation.ADDITION, on);
        mod(p, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.2, AttributeModifier.Operation.MULTIPLY_TOTAL, on);
        mod(p, Attributes.KNOCKBACK_RESISTANCE, KB_ID, 0.5, AttributeModifier.Operation.ADDITION, on);
    }

    private static void mod(Player p, Attribute attr, UUID id, double amount,
                            AttributeModifier.Operation op, boolean on) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        boolean has = inst.getModifier(id) != null;
        if (on && !has) inst.addTransientModifier(new AttributeModifier(id, "Nano suit", amount, op));
        else if (!on && has) inst.removeModifier(id);
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        if (e.player instanceof ServerPlayer fp) FlightLogic.tick(fp);
        if (e.player.tickCount % 20 != 0) return;
        boolean active = NanoData.isActive(e.player);
        boolean should = active && NanoData.hasSuit(e.player);
        if (active && !should) {
            NanoData.setActive(e.player, false);
            NanoData.setCannon(e.player, false);
            FlightLogic.shutdown((ServerPlayer) e.player);
            NetworkHandler.sync((ServerPlayer) e.player);
        } else if (!active && NanoData.isCannon(e.player)) {
            NanoData.setCannon(e.player, false);
            NetworkHandler.sync((ServerPlayer) e.player);
        }
        apply(e.player, should);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        CannonLogic.forget(e.getEntity().getUUID());
        if (e.getEntity() instanceof ServerPlayer sp) FlightLogic.shutdown(sp);
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        CompoundTag old = e.getOriginal().getPersistentData();
        if (old.contains(NanoData.ROOT)) {
            e.getEntity().getPersistentData().put(NanoData.ROOT, old.getCompound(NanoData.ROOT).copy());
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            apply(sp, NanoData.isActive(sp) && NanoData.hasSuit(sp));
            NetworkHandler.sync(sp);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            FlightLogic.shutdown(sp);
            apply(sp, NanoData.isActive(sp) && NanoData.hasSuit(sp));
            NetworkHandler.sync(sp);
        }
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) NetworkHandler.sync(sp);
    }

    /** Игрок увидел другого игрока: сразу сообщаем, надет ли на том костюм. */
    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer target) {
            NetworkHandler.syncTo(viewer, target);
        }
    }
}
