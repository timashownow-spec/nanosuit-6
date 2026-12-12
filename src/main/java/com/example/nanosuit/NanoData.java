package com.example.nanosuit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Хранение отдельного слота и состояния костюма в persistent data игрока. */
public final class NanoData {
    public static final String ROOT = "nanosuit";

    private NanoData() {}

    private static CompoundTag tag(Player p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(ROOT)) data.put(ROOT, new CompoundTag());
        return data.getCompound(ROOT);
    }

    public static ItemStack getStack(Player p) {
        CompoundTag t = tag(p);
        return t.contains("slot") ? ItemStack.of(t.getCompound("slot")) : ItemStack.EMPTY;
    }

    public static void setStack(Player p, ItemStack s) {
        tag(p).put("slot", s.save(new CompoundTag()));
    }

    public static boolean isActive(Player p) {
        return tag(p).getBoolean("active");
    }

    public static void setActive(Player p, boolean active) {
        tag(p).putBoolean("active", active);
    }

    /** Рука-пушка выдвинута. */
    public static boolean isCannon(Player p) {
        return tag(p).getBoolean("cannon");
    }

    public static void setCannon(Player p, boolean cannon) {
        tag(p).putBoolean("cannon", cannon);
    }

    public static final int MODE_NONE = 0;
    public static final int MODE_WATER = 1;
    public static final int MODE_LAVA = 2;

    /** Маска (шлем) снята. */
    public static boolean isMask(Player p) {
        return tag(p).getBoolean("maskOff");
    }

    public static void setMask(Player p, boolean off) {
        tag(p).putBoolean("maskOff", off);
    }

    /** Меха-броня («усиленные пластины») надета. */
    public static boolean isMech(Player p) {
        return tag(p).getBoolean("mech");
    }

    public static void setMech(Player p, boolean v) {
        tag(p).putBoolean("mech", v);
    }

    /** До какого игрового времени идёт сборка меха (в это время повторное нажатие игнорируется). */
    public static long getMechBusy(Player p) {
        return tag(p).getLong("mechBusy");
    }

    public static void setMechBusy(Player p, long t) {
        tag(p).putLong("mechBusy", t);
    }

    /** Реактивный полёт включён. */
    public static boolean isFlight(Player p) {
        return tag(p).getBoolean("flight");
    }

    public static void setFlight(Player p, boolean v) {
        tag(p).putBoolean("flight", v);
    }

    public static long getFlightAt(Player p) {
        return tag(p).getLong("flightAt");
    }

    public static void setFlightAt(Player p, long t) {
        tag(p).putLong("flightAt", t);
    }

    /** Особый режим в жидкости: MODE_NONE / MODE_WATER (водное скольжение) / MODE_LAVA (жаростойкость). */
    public static int getMode(Player p) {
        return tag(p).getInt("mode");
    }

    public static void setMode(Player p, int m) {
        tag(p).putInt("mode", m);
    }

    /** Игровое время (тики), когда режим закончится. */
    public static long getModeEnd(Player p) {
        return tag(p).getLong("modeEnd");
    }

    public static void setModeEnd(Player p, long t) {
        tag(p).putLong("modeEnd", t);
    }

    /** Когда игрок последний раз был в «своей» жидкости. */
    public static long getModeSeen(Player p) {
        return tag(p).getLong("modeSeen");
    }

    public static void setModeSeen(Player p, long t) {
        tag(p).putLong("modeSeen", t);
    }

    /** До какого игрового времени режим перезаряжается. */
    public static long getModeCd(Player p) {
        return tag(p).getLong("modeCd");
    }

    public static void setModeCd(Player p, long t) {
        tag(p).putLong("modeCd", t);
    }

    /** Чип с костюмом лежит в слоте, то есть вживлён. */
    public static boolean hasSuit(Player p) {
        return getStack(p).getItem() instanceof NanoSuitItem;
    }
}
