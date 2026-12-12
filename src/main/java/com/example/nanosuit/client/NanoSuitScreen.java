package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuitMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Полупрозрачное зелёное окно нано-костюма (без текстур - рисуется кодом) с двумя вкладками:
 * «слот» (чип-имплант + инвентарь) и «улучшения» (сетка улучшений костюма; пока почти все
 * заблокированы - заготовка под будущие обновления).
 */
public class NanoSuitScreen extends AbstractContainerScreen<NanoSuitMenu> {
    private static final int PANEL = 0x77002A14;
    private static final int EDGE = 0xCC00FF66;
    private static final int SLOT_BG = 0x66004D26;
    private static final int TEXT = 0x66FFAA;

    private static final int CARD_W = 76;
    private static final int CARD_H = 36;

    /** Улучшение: id (для ключей перевода upgrade.nanosuit.<id>[.desc]) и установлено ли оно. */
    private record Upgrade(String id, boolean installed) {}

    private static final Upgrade[] UPGRADES = {
            new Upgrade("arm_cannon", true),
            new Upgrade("jet_flight", true),
            new Upgrade("armor_plating", true),
            new Upgrade("energy_shield", false),
            new Upgrade("nano_repair", false),
            new Upgrade("reactor_mk2", false),
    };

    private boolean upgradesTab;
    private Button tabButton;

    public NanoSuitScreen(NanoSuitMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void init() {
        super.init();
        tabButton = addRenderableWidget(new NanoButton(leftPos + imageWidth - 66, topPos + 3, 60, 13,
                tabLabel(), b -> setTab(!upgradesTab)));
        menu.setHideSlots(upgradesTab);
    }

    private Component tabLabel() {
        return Component.translatable(upgradesTab ? "gui.nanosuit.back" : "gui.nanosuit.upgrades");
    }

    private void setTab(boolean upgrades) {
        this.upgradesTab = upgrades;
        menu.setHideSlots(upgrades);
        if (tabButton != null) tabButton.setMessage(tabLabel());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        super.render(g, mx, my, pt);
        if (upgradesTab) {
            renderCardTooltip(g, mx, my);
        } else {
            this.renderTooltip(g, mx, my);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        g.fill(x, y, x + w, y + h, PANEL);
        frame(g, x, y, w, h);

        if (upgradesTab) {
            for (int i = 0; i < UPGRADES.length; i++) {
                drawCard(g, i, mx, my);
            }
            g.drawWordWrap(font, Component.translatable("gui.nanosuit.upgrades.hint"),
                    x + 8, y + 142, w - 16, 0x88FFAA);
            return;
        }

        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, SLOT_BG);
            frame(g, sx, sy, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        if (upgradesTab) {
            g.drawString(font, Component.translatable("gui.nanosuit.upgrades.title"), 8, 6, TEXT, false);
            return;
        }
        g.drawString(font, title, 8, 6, TEXT, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, TEXT, false);
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, EDGE);
        g.fill(x, y + h - 1, x + w, y + h, EDGE);
        g.fill(x, y, x + 1, y + h, EDGE);
        g.fill(x + w - 1, y, x + w, y + h, EDGE);
    }

    private int cardX(int i) {
        return leftPos + 8 + (i % 2) * (CARD_W + 8);
    }

    private int cardY(int i) {
        return topPos + 22 + (i / 2) * (CARD_H + 4);
    }

    private void drawCard(GuiGraphics g, int i, int mx, int my) {
        Upgrade u = UPGRADES[i];
        int cx = cardX(i), cy = cardY(i);
        boolean hover = mx >= cx && mx < cx + CARD_W && my >= cy && my < cy + CARD_H;
        int accent = u.installed() ? 0xFF00FF66 : 0xFF3F5A4A;

        g.fill(cx, cy, cx + CARD_W, cy + CARD_H, u.installed() ? 0x6600502A : 0x55101A14);
        frame(g, cx, cy, CARD_W, CARD_H);
        if (hover) frame(g, cx + 1, cy + 1, CARD_W - 2, CARD_H - 2);

        // цветная полоска слева вместо значка: установлено - зелёная, закрыто - серая
        g.fill(cx + 1, cy + 1, cx + 3, cy + CARD_H - 1, accent);

        // название: не больше двух строк, чтобы не налезать на строку статуса
        List<FormattedCharSequence> lines = font.split(
                Component.translatable("upgrade.nanosuit." + u.id()), CARD_W - 12);
        for (int l = 0; l < Math.min(2, lines.size()); l++) {
            g.drawString(font, lines.get(l), cx + 8, cy + 4 + l * 10,
                    u.installed() ? 0x66FFAA : 0x8FA898, false);
        }
        g.drawString(font, Component.translatable(u.installed()
                        ? "gui.nanosuit.upgrades.installed" : "gui.nanosuit.upgrades.locked"),
                cx + 8, cy + CARD_H - 11, u.installed() ? 0x00FF66 : 0x6F8A78, false);
    }

    private void renderCardTooltip(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < UPGRADES.length; i++) {
            int cx = cardX(i), cy = cardY(i);
            if (mx >= cx && mx < cx + CARD_W && my >= cy && my < cy + CARD_H) {
                Upgrade u = UPGRADES[i];
                g.renderComponentTooltip(font, List.of(
                        Component.translatable("upgrade.nanosuit." + u.id()).withStyle(ChatFormatting.GREEN),
                        Component.translatable("upgrade.nanosuit." + u.id() + ".desc").withStyle(ChatFormatting.GRAY)
                ), mx, my);
                return;
            }
        }
    }

    /** Кнопка в общем зелёном стиле интерфейса. */
    private static class NanoButton extends Button {
        NanoButton(int x, int y, int w, int h, Component label, Button.OnPress onPress) {
            super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean hot = isHoveredOrFocused();
            int x = getX(), y = getY();
            g.fill(x, y, x + width, y + height, hot ? 0xAA00A04A : 0x88004D26);
            frame(g, x, y, width, height);
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                    x + width / 2, y + (height - 8) / 2, hot ? 0xFFFFFF : TEXT);
        }
    }
}
