package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Monster;

import java.util.UUID;

/**
 * Данные для системных сообщений HUD (опасность, угрозы рядом, перегрев и т. д.).
 * Обновляется раз в тик на клиенте; здесь же срабатывают звуки «КОСТЮМ НА ГОТОВЕ» и «ОПАСНОСТЬ».
 */
public final class NanoStatus {
    /** Здоровье упало до этой доли от максимума - включается тревога. */
    private static final float LOW_HP_RATIO = 0.3F;
    /** Радиус поиска враждебных существ, блоков. */
    private static final double THREAT_RADIUS = 16.0;

    public static volatile boolean lowHp;
    public static volatile boolean onFire;
    public static volatile boolean lowAir;
    public static volatile boolean hungry;
    public static volatile int threats;
    /** Когда костюм закончил сборку (мс); -1 - давно или не собирался. */
    public static volatile long readyAt = -1L;
    /** Время последнего выстрела из руки-пушки (мс), для шкалы перезарядки и ограничения скорострельности. */
    public static volatile long lastShotMs = 0L;
    /** Сколько выстрелов отправлено (для чередования стволов меха). */
    public static volatile int shotCount = 0;
    /** Когда мех закончил сборку (мс); -1 - давно. */
    public static volatile long mechReadyAt = -1L;
    private static boolean wasMechAssembling;

    private static boolean wasAssembling;
    private static boolean wasLow;
    private static int tick;

    private NanoStatus() {}

    public static void reset() {
        lowHp = false;
        onFire = false;
        lowAir = false;
        hungry = false;
        threats = 0;
        readyAt = -1L;
        mechReadyAt = -1L;
        wasMechAssembling = false;
        wasAssembling = false;
        wasLow = false;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            reset();
            return;
        }
        UUID id = p.getUUID();
        boolean active = ClientState.isActive(id);
        float progress = ClientState.progress(id);

        // сборка только что закончилась: «КОСТЮМ НА ГОТОВЕ»
        boolean assembling = active && progress < 1.0F;
        if (wasAssembling && active && progress >= 1.0F) {
            readyAt = System.currentTimeMillis();
            p.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 1.6F);
        }
        wasAssembling = assembling;

        boolean mechAsm = ClientState.isMechAssembling(id);
        if (wasMechAssembling && ClientState.isMech(id) && ClientState.mechProgress(id) >= 1.0F) {
            mechReadyAt = System.currentTimeMillis();
            p.playSound(SoundEvents.ANVIL_LAND, 0.7F, 1.2F);
            p.playSound(SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.3F);
        }
        wasMechAssembling = mechAsm;

        // тревоги работают только у полностью собранного костюма
        if (!active || progress < 1.0F) {
            lowHp = false;
            onFire = false;
            lowAir = false;
            hungry = false;
            threats = 0;
            wasLow = false;
            return;
        }

        boolean low = p.isAlive() && p.getHealth() / Math.max(1.0F, p.getMaxHealth()) <= LOW_HP_RATIO;
        if (low && !wasLow) {
            p.playSound(SoundEvents.BELL_BLOCK, 0.7F, 2.0F);
        }
        wasLow = low;
        lowHp = low;

        onFire = p.isOnFire();
        lowAir = p.getAirSupply() < p.getMaxAirSupply() * 0.3F;
        hungry = p.getFoodData().getFoodLevel() <= 6;

        if (++tick % 10 == 0) {
            int count = 0;
            for (Monster m : mc.level.getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(THREAT_RADIUS))) {
                if (m.isAlive()) count++;
            }
            threats = count;
        }
    }
}
