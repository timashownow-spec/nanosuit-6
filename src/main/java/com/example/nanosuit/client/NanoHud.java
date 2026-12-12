package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.Locale;

/**
 * Полупрозрачный зелёный HUD нано-костюма: статус и шкалы, лог загрузки систем,
 * системные сообщения (ОПАСНОСТЬ, КОСТЮМ НА ГОТОВЕ, перегрев, кислород, энергия, угрозы рядом).
 * Все тексты - в lang-файлах (hud.nanosuit.*), есть русский и английский.
 */
public final class NanoHud {
    private NanoHud() {}

    /** Пороги прогресса, с которых в логе загрузки появляется очередная строка. */
    private static final float[] BOOT_AT = {0.00F, 0.20F, 0.50F, 0.80F};

    public static final IGuiOverlay OVERLAY = (gui, g, partialTick, w, h) -> {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) return;

        float prog = ClientState.progress(p.getUUID());
        long now = System.currentTimeMillis();
        Font font = mc.font;
        if (prog <= 0.0F) {
            // костюм не надет: показываем только сообщение о вживлении чипа
            implantAlert(g, font, w / 2, 20, p.getUUID());
            return;
        }
        final java.util.UUID myId = p.getUUID();
        boolean active = ClientState.isActive(myId);
        final int fmode = ClientState.mode(myId);
        final boolean mechAsm = ClientState.isMechAssembling(myId);
        final boolean mechOn = ClientState.isMech(myId);
        final float mprog = ClientState.mechProgress(myId);
        final boolean flying = ClientState.isFlying(myId);
        final float fprog = ClientState.flightProgress(myId);
        boolean danger = NanoStatus.lowHp;

        final int main = danger ? 0xFF3A3A : 0x00FF66;   // основной цвет интерфейса (RGB)
        final int c = 0xAA000000 | main;                  // линии
        final int dim = 0x55003D1E;                       // подложка панелей

        // --- оттенок экрана: зелёное «дыхание», вспышка при сборке, красная кайма при опасности
        double pulse = 0.5 + 0.5 * Math.sin(now / 600.0);
        double flash = prog < 1.0F ? 40.0 * (1.0 - prog) : 0.0;
        g.fill(0, 0, w, h, ((int) (14 + 10 * pulse + flash) << 24) | 0x00FF66);
        // сборка меха: синий оттенок и кинематографичные чёрные полосы сверху и снизу
        if (mechAsm || (!mechOn && mprog > 0.0F)) {
            g.fill(0, 0, w, h, ((int) (16 + 14 * pulse) << 24) | 0x3070FF);
            float ease = Math.min(1.0F, Math.min(mprog, 1.0F - mprog) * 6.0F + (mechAsm ? 0.0F : 0.0F));
            if (mechAsm) ease = Math.min(1.0F, Math.min(mprog * 8.0F, (1.0F - mprog) * 8.0F));
            int bar = (int) (h * 0.11F * Mth.clamp(ease, 0.0F, 1.0F));
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
        }
        if (fmode == com.example.nanosuit.NanoData.MODE_WATER) g.fill(0, 0, w, h, 0x2240C8FF);
        if (fmode == com.example.nanosuit.NanoData.MODE_LAVA) g.fill(0, 0, w, h, 0x26FF8A30);
        // линии скорости по краям экрана при быстром полёте
        double flySpeed = p.getDeltaMovement().length();
        if (flying && fprog >= 0.5F && flySpeed > 0.45) {
            int la = (int) (Mth.clamp((flySpeed - 0.45) / 0.6, 0.0, 1.0) * 80.0);
            for (int i = 0; i < 18; i++) {
                float ph = ((now + i * 137L) % 500L) / 500.0F;
                int yy = (int) ((i * 97L) % Math.max(1, h));
                int len = 16 + (i % 5) * 8;
                int xx = (i % 2 == 0) ? (int) (ph * w * 0.28F) : w - len - (int) (ph * w * 0.28F);
                g.fill(xx, yy, xx + len, yy + 1, (la << 24) | 0x66FFE0);
            }
        }
        if (danger) {
            int ra = (int) (24 + 36 * Math.abs(Math.sin(now / 250.0)));
            int red = (ra << 24) | 0xFF2020;
            int edge = 16;
            g.fill(0, 0, w, edge, red);
            g.fill(0, h - edge, w, h, red);
            g.fill(0, edge, edge, h - edge, red);
            g.fill(w - edge, edge, w, h - edge, red);
        }

        // --- угловые скобки
        final int len = 24, t = 2, m = 6;
        g.fill(m, m, m + len, m + t, c);                 g.fill(m, m, m + t, m + len, c);
        g.fill(w - m - len, m, w - m, m + t, c);         g.fill(w - m - t, m, w - m, m + len, c);
        g.fill(m, h - m - t, m + len, h - m, c);         g.fill(m, h - m - len, m + t, h - m, c);
        g.fill(w - m - len, h - m - t, w - m, h - m, c); g.fill(w - m - t, h - m - len, w - m, h - m, c);

        // --- левая панель: статус костюма
        int x = 14, y = 14, pw = 170;
        g.fill(x - 4, y - 4, x + pw + 4, y + 120, dim);
        g.fill(x - 4, y - 4, x + pw + 4, y - 3, c);
        int percent = (int) (prog * 100.0F);
        Component title;
        if (!active) {
            title = Component.translatable("hud.nanosuit.title.disassembling", percent);
        } else if (prog < 1.0F) {
            title = Component.translatable("hud.nanosuit.title.assembling", percent);
        } else {
            title = Component.translatable("hud.nanosuit.title.online");
        }
        g.drawString(font, title, x, y, 0xCC000000 | (danger ? 0xFF6A6A : 0x66FFAA), false);

        float hp = Math.min(1.0F, p.getHealth() / Math.max(1.0F, p.getMaxHealth()));
        bar(g, x, y + 14, pw, 6, hp, danger ? 0xCCFF3A3A : 0xCC00FF66, dim);
        float armor = Math.min(1.0F, p.getArmorValue() / 30.0F);
        bar(g, x, y + 26, pw, 6, armor, 0xCC66FFE0, dim);

        g.drawString(font, Component.translatable("hud.nanosuit.stats", (int) p.getHealth(), p.getArmorValue()),
                x, y + 36, 0xAA66FFAA, false);
        double speed = p.getDeltaMovement().horizontalDistance() * 20.0;
        g.drawString(font, Component.translatable("hud.nanosuit.motion",
                        String.format(Locale.ROOT, "%.1f", speed), (int) p.getY()),
                x, y + 48, 0xAA66FFAA, false);

        // --- рука-пушка: статус, шкала перезарядки и прицел
        boolean cannon = ClientState.isCannon(myId);
        float cprog = ClientState.cannonProgress(myId);
        float cool = Mth.clamp((now - NanoStatus.lastShotMs) / (mechOn ? 250.0F : 600.0F), 0.0F, 1.0F);
        String cstate = !cannon ? (cprog > 0.0F ? "retract" : "stowed")
                : cprog < 1.0F ? "deploying"
                : cool < 1.0F ? "cooling" : "ready";
        boolean armed = cannon && cprog >= 1.0F;
        int cannonColor = armed && cool < 1.0F ? 0xFFB030 : 0x66FFAA;
        g.drawString(font, Component.translatable((mechOn ? "hud.nanosuit.guns." : "hud.nanosuit.cannon.") + cstate), x, y + 60,
                0xCC000000 | (armed ? cannonColor : 0x66FFAA), false);
        if (armed) {
            bar(g, x, y + 71, pw, 4, cool, 0xCC000000 | (cool < 1.0F ? 0xFFB030 : 0x00FF66), dim);
            int rcx = w / 2, rcy = h / 2;
            int rc = 0xCC000000 | cannonColor;
            g.fill(rcx - 1, rcy - 11, rcx + 1, rcy - 6, rc);
            g.fill(rcx - 1, rcy + 6, rcx + 1, rcy + 11, rc);
            g.fill(rcx - 11, rcy - 1, rcx - 6, rcy + 1, rc);
            g.fill(rcx + 6, rcy - 1, rcx + 11, rcy + 1, rc);
        }

        // --- реактивный полёт: статус и шкала тяги
        String fstate = flying ? (fprog < 1.0F ? "takeoff" : "active")
                : fprog > 0.0F ? "landing"
                : fmode != 0 ? "blocked" : "ready";
        int fcol = flying ? 0x66FFE0 : fmode != 0 ? 0xFFB030 : 0x66FFAA;
        g.drawString(font, Component.translatable("hud.nanosuit.flight." + fstate), x, y + 84,
                0xCC000000 | fcol, false);
        float thrustFrac = flying ? Mth.clamp((float) (flySpeed / 1.0), 0.05F, 1.0F) : 0.0F;
        bar(g, x, y + 95, pw, 4, thrustFrac, 0xCC66FFE0, dim);

        // --- меха-броня: статус
        String mstate = mechAsm ? "assembling" : mechOn ? "online" : mprog > 0.0F ? "retract" : "off";
        g.drawString(font, Component.translatable("hud.nanosuit.mech." + mstate,
                        (int) (mprog * 100.0F)), x, y + 104,
                0xCC000000 | (mechOn ? 0x66B0FF : 0x66FFAA), false);
        if (mechAsm || (!mechOn && mprog > 0.0F)) {
            bar(g, x, y + 115, pw, 4, mprog, 0xCC4C8CFF, dim);
        }

        // --- правая панель: лог загрузки систем
        int rx = w - 14 - 210;
        int lines = active ? 0 : 1;
        if (active) {
            for (float th : BOOT_AT) if (prog >= th) lines++;
        }
        if (lines > 0) {
            g.fill(rx - 4, y - 4, rx + 214, y + 6 + lines * 12, dim);
            g.fill(rx - 4, y - 4, rx + 214, y - 3, c);
            if (!active) {
                g.drawString(font, Component.translatable("hud.nanosuit.boot.retract"), rx, y, 0xCCFFB030, false);
            } else {
                int row = 0;
                for (int i = 0; i < BOOT_AT.length; i++) {
                    if (prog < BOOT_AT[i]) continue;
                    boolean done = prog >= Math.min(1.0F, BOOT_AT[i] + 0.2F);
                    int col = done ? 0xCC66FFAA : 0xCCFFE066;
                    g.drawString(font, Component.translatable("hud.nanosuit.boot." + i)
                            .append(done ? " [OK]" : " ..."), rx, y + row * 12, col, false);
                    row++;
                }
            }
        }

        // --- системные сообщения по центру сверху
        int cx = w / 2;
        int ay = 20;
        ay += implantAlert(g, font, cx, ay, myId);
        if (active && NanoStatus.readyAt > 0) {
            long age = now - NanoStatus.readyAt;
            if (age < 3500L) {
                float fade = age > 2800L ? 1.0F - (age - 2800L) / 700.0F : 1.0F;
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.ready"),
                        null, 0x4DFF99, fade, true);
            }
        }
        if (active && prog >= 1.0F) {
            if (mechAsm) {
                long leftMs = (long) ((1.0F - mprog) * ClientState.MECH_MS);
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.mech.asm"),
                        Component.translatable("hud.nanosuit.alert.mech.asm.sub",
                                String.format(Locale.ROOT, "%.1f", leftMs / 1000.0)),
                        0x5C9CFF, 1.0F, true);
                bar(g, cx - 90, ay - 2, 180, 4, mprog, 0xCC5C9CFF, dim);
                ay += 8;
            } else if (NanoStatus.mechReadyAt > 0 && now - NanoStatus.mechReadyAt < 3500L) {
                long age = now - NanoStatus.mechReadyAt;
                float fade = age > 2800L ? 1.0F - (age - 2800L) / 700.0F : 1.0F;
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.mech.ready"),
                        null, 0x5C9CFF, fade, true);
            }
            if (fmode != 0) {
                long left = ClientState.modeLeftMs(myId);
                boolean lava = fmode == com.example.nanosuit.NanoData.MODE_LAVA;
                float blink = left < 3000L && (now / 200L) % 2L == 0L ? 0.55F : 1.0F;
                ay += alert(g, font, cx, ay,
                        Component.translatable("hud.nanosuit.alert.mode." + (lava ? "lava" : "water")),
                        Component.translatable("hud.nanosuit.alert.mode.sub",
                                String.format(Locale.ROOT, "%.1f", left / 1000.0)),
                        lava ? 0xFF8A30 : 0x40C8FF, blink, true);
            } else if (flying && fprog < 1.0F) {
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.flight.start"),
                        null, 0x66FFE0, 1.0F, true);
            } else if (flying) {
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.flight"),
                        Component.translatable("hud.nanosuit.alert.flight.sub", (int) p.getY(),
                                String.format(Locale.ROOT, "%.1f", p.getDeltaMovement().length() * 20.0)),
                        0x66FFE0, 1.0F, false);
            } else if (fprog > 0.0F) {
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.flight.land"),
                        null, 0x66FFAA, 1.0F, false);
            }
            if (NanoStatus.lowHp) {
                float blink = ((now / 250L) % 2L == 0L) ? 1.0F : 0.55F;
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.danger"),
                        Component.translatable("hud.nanosuit.alert.danger.sub", (int) p.getHealth()),
                        0xFF3A3A, blink, true);
            }
            if (NanoStatus.onFire && fmode != com.example.nanosuit.NanoData.MODE_LAVA) {
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.fire"),
                        null, 0xFFB030, 1.0F, false);
            }
            if (NanoStatus.lowAir && fmode != com.example.nanosuit.NanoData.MODE_WATER) {
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.air"),
                        null, 0x40C8FF, 1.0F, false);
            }
            if (NanoStatus.hungry) {
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.hunger"),
                        null, 0xFFE066, 1.0F, false);
            }
            if (NanoStatus.threats > 0) {
                ay += alert(g, font, cx, ay, Component.translatable("hud.nanosuit.alert.threat", NanoStatus.threats),
                        null, 0xFF8A30, 1.0F, false);
            }
        }
    };

    /** Сколько мс висит сообщение о вживлении чипа. */
    private static final long IMPLANT_ALERT_MS = 4300L;

    /** Сообщение «ИМПЛАНТ УСТАНОВЛЕН» после вставки чипа в слот; возвращает занятую высоту (0 - не показано). */
    private static int implantAlert(GuiGraphics g, Font font, int cx, int y, java.util.UUID id) {
        long age = ClientState.implantAgeMs(id);
        if (age >= IMPLANT_ALERT_MS) return 0;
        float fade = age > 3600L ? 1.0F - (age - 3600L) / 700.0F : 1.0F;
        return alert(g, font, cx, y, Component.translatable("hud.nanosuit.alert.implant"),
                Component.translatable("hud.nanosuit.alert.implant.sub"), 0x66C8FF, fade, false);
    }

    /** Рисует одно сообщение с рамкой по центру; возвращает занятую высоту вместе с отступом. */
    private static int alert(GuiGraphics g, Font font, int cx, int y, Component title, Component sub,
                             int rgb, float alpha, boolean big) {
        int a = (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        if (a < 8) return 0; // при совсем малой альфе шрифт рисует текст непрозрачным

        float scale = big ? 2.0F : 1.0F;
        int titleW = (int) (font.width(title) * scale);
        int subW = sub == null ? 0 : font.width(sub);
        int boxW = Math.max(titleW, subW) + 20;
        int boxH = (int) (9 * scale) + (sub == null ? 0 : 12) + 8;
        int x0 = cx - boxW / 2;

        int text = (a << 24) | rgb;
        int back = ((a * 40 / 100) << 24) | (rgb & 0x3F3F3F);
        g.fill(x0, y, x0 + boxW, y + boxH, back);
        g.fill(x0, y, x0 + boxW, y + 1, text);
        g.fill(x0, y + boxH - 1, x0 + boxW, y + boxH, text);
        g.fill(x0, y, x0 + 1, y + boxH, text);
        g.fill(x0 + boxW - 1, y, x0 + boxW, y + boxH, text);

        g.pose().pushPose();
        g.pose().translate(cx, y + 4, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawCenteredString(font, title, 0, 0, text);
        g.pose().popPose();
        if (sub != null) {
            g.drawCenteredString(font, sub, cx, y + 4 + (int) (9 * scale) + 3, text);
        }
        return boxH + 4;
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color, int bg) {
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + (int) (w * frac), y + h, color);
    }
}
