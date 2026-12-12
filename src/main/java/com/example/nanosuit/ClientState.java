package com.example.nanosuit;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Клиентское состояние костюмов: кто в костюме, у кого выдвинута рука-пушка, у кого вживлён чип,
 * и на каком этапе соответствующие анимации. Класс без клиентских зависимостей, безопасен и на сервере.
 */
public final class ClientState {
    /** Длительность сборки/разборки костюма, мс. */
    public static final long DURATION_MS = 2200L;
    /** Длительность выдвижения/убирания руки-пушки, мс. */
    public static final long CANNON_MS = 900L;
    /** Длительность взлёта/посадки, мс. */
    public static final long FLY_MS = 900L;
    /** Сборка/разборка меха-брони, мс (5 секунд). */
    public static final long MECH_MS = 5000L;
    /** Снятие/надевание маски, мс. */
    public static final long MASK_MS = 1300L;

    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> CANNON = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> IMPLANTED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> MECH = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> MECH_CHANGED = new ConcurrentHashMap<>();
    private static final Set<UUID> MASK = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> MASK_CHANGED = new ConcurrentHashMap<>();
    private static final Set<UUID> FLYING = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> FLY_CHANGED = new ConcurrentHashMap<>();
    /** Режим в жидкости (NanoData.MODE_*), конец режима и момент его начала (мс). */
    private static final Map<UUID, Integer> MODE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MODE_END = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MODE_AT = new ConcurrentHashMap<>();

    /** Момент «условного» начала текущей анимации (с учётом уже пройденной части). */
    private static final Map<UUID, Long> CHANGED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CANNON_CHANGED = new ConcurrentHashMap<>();
    /** Когда чип был вживлён (для анимации вживления); нет записи - давно. */
    private static final Map<UUID, Long> IMPLANT_AT = new ConcurrentHashMap<>();

    private ClientState() {}

    /**
     * @param animate true - сменить состояние с анимацией (нажатие клавиши, вставка чипа в слот);
     *                false - мгновенно (вход в мир, появление игрока в зоне видимости)
     */
    public static void set(UUID player, boolean active, boolean animate, boolean implanted, boolean cannon,
                           boolean flying, int mode, int modeMs, boolean mech, boolean mask) {
        boolean wasImplanted = IMPLANTED.contains(player);
        if (animate && implanted && !wasImplanted) {
            IMPLANT_AT.put(player, System.currentTimeMillis());
        } else if (!implanted || !animate) {
            IMPLANT_AT.remove(player);
        }

        toggle(ACTIVE, CHANGED, player, active, animate, DURATION_MS);
        toggle(CANNON, CANNON_CHANGED, player, active && cannon, animate, CANNON_MS);
        toggle(MASK, MASK_CHANGED, player, active && mask, animate, MASK_MS);
        toggle(MECH, MECH_CHANGED, player, active && mech, animate, MECH_MS);
        toggle(FLYING, FLY_CHANGED, player, active && flying, animate, FLY_MS);
        int oldMode = MODE.getOrDefault(player, 0);
        if (active && mode != 0) {
            long now = System.currentTimeMillis();
            MODE.put(player, mode);
            MODE_END.put(player, now + modeMs);
            if (oldMode != mode) MODE_AT.put(player, now);
        } else {
            MODE.remove(player);
            MODE_END.remove(player);
            MODE_AT.remove(player);
        }
        if (implanted) IMPLANTED.add(player);
        else IMPLANTED.remove(player);
    }

    private static void toggle(Set<UUID> set, Map<UUID, Long> changed, UUID id, boolean now,
                               boolean animate, long duration) {
        boolean was = set.contains(id);
        if (animate && was != now) {
            // если нажали посреди анимации - продолжаем с того же места, без скачка
            float cur = progress(set, changed, id, duration);
            float done = now ? cur : 1.0F - cur;
            changed.put(id, System.currentTimeMillis() - (long) (done * duration));
        } else if (!animate) {
            changed.remove(id);
        }
        if (now) set.add(id);
        else set.remove(id);
    }

    private static float progress(Set<UUID> set, Map<UUID, Long> changed, UUID id, long duration) {
        boolean on = set.contains(id);
        Long start = changed.get(id);
        if (start == null) return on ? 1.0F : 0.0F;
        float t = (System.currentTimeMillis() - start) / (float) duration;
        if (t >= 1.0F) {
            changed.remove(id, start);
            return on ? 1.0F : 0.0F;
        }
        if (t < 0.0F) t = 0.0F;
        return on ? t : 1.0F - t;
    }

    // ---- костюм

    /** Костюм включён (целевое состояние, без учёта анимации). */
    public static boolean isActive(UUID player) {
        return ACTIVE.contains(player);
    }

    /** Насколько костюм «собран»: 0 - нет, 1 - полностью. При снятии идёт от 1 к 0. */
    public static float progress(UUID player) {
        return progress(ACTIVE, CHANGED, player, DURATION_MS);
    }

    /** Идёт ли сейчас анимация сборки или разборки. */
    public static boolean isAnimating(UUID player) {
        progress(player); // заодно убирает завершившуюся анимацию
        return CHANGED.containsKey(player);
    }

    // ---- рука-пушка

    public static boolean isCannon(UUID player) {
        return CANNON.contains(player);
    }

    /** Насколько пушка выдвинута: 0 - убрана, 1 - готова к стрельбе. */
    public static float cannonProgress(UUID player) {
        return progress(CANNON, CANNON_CHANGED, player, CANNON_MS);
    }

    public static boolean isCannonAnimating(UUID player) {
        cannonProgress(player);
        return CANNON_CHANGED.containsKey(player);
    }

    // ---- маска

    /** Маска снята (целевое состояние). */
    public static boolean isMaskOff(UUID player) {
        return MASK.contains(player);
    }

    /** 0 - маска на месте, 1 - полностью снята. */
    public static float maskProgress(UUID player) {
        return progress(MASK, MASK_CHANGED, player, MASK_MS);
    }

    public static boolean isMaskAnimating(UUID player) {
        maskProgress(player);
        return MASK_CHANGED.containsKey(player);
    }

    // ---- меха-броня

    public static boolean isMech(UUID player) {
        return MECH.contains(player);
    }

    /** 0 - мех не надет, 1 - собран полностью; при снятии идёт от 1 к 0. */
    public static float mechProgress(UUID player) {
        return progress(MECH, MECH_CHANGED, player, MECH_MS);
    }

    /** Мех сейчас собирается (целевое состояние - надет, но сборка не завершена). */
    public static boolean isMechAssembling(UUID player) {
        return MECH.contains(player) && mechProgress(player) < 1.0F;
    }

    public static boolean isMechAnimating(UUID player) {
        mechProgress(player);
        return MECH_CHANGED.containsKey(player);
    }

    // ---- полёт

    public static boolean isFlying(UUID player) {
        return FLYING.contains(player);
    }

    /** Взлёт/посадка: 0 - на земле, 1 - полностью в режиме полёта. */
    public static float flightProgress(UUID player) {
        return progress(FLYING, FLY_CHANGED, player, FLY_MS);
    }

    // ---- режим в жидкости

    /** NanoData.MODE_NONE / MODE_WATER / MODE_LAVA. */
    public static int mode(UUID player) {
        return MODE.getOrDefault(player, 0);
    }

    /** Сколько мс осталось до конца режима. */
    public static long modeLeftMs(UUID player) {
        Long end = MODE_END.get(player);
        return end == null ? 0L : Math.max(0L, end - System.currentTimeMillis());
    }

    /** Сколько мс прошло с начала режима. */
    public static long modeAgeMs(UUID player) {
        Long at = MODE_AT.get(player);
        return at == null ? Long.MAX_VALUE : System.currentTimeMillis() - at;
    }

    // ---- имплант

    public static boolean isImplanted(UUID player) {
        return IMPLANTED.contains(player);
    }

    /** Сколько мс прошло с вживления чипа; Long.MAX_VALUE - давно или чипа нет. */
    public static long implantAgeMs(UUID player) {
        Long at = IMPLANT_AT.get(player);
        if (at == null) return Long.MAX_VALUE;
        long age = System.currentTimeMillis() - at;
        if (age > 10_000L) {
            IMPLANT_AT.remove(player, at);
            return Long.MAX_VALUE;
        }
        return age;
    }

    public static void clear() {
        ACTIVE.clear();
        CANNON.clear();
        IMPLANTED.clear();
        CHANGED.clear();
        CANNON_CHANGED.clear();
        IMPLANT_AT.clear();
        MASK.clear();
        MASK_CHANGED.clear();
        MECH.clear();
        MECH_CHANGED.clear();
        FLYING.clear();
        FLY_CHANGED.clear();
        MODE.clear();
        MODE_END.clear();
        MODE_AT.clear();
    }
}
