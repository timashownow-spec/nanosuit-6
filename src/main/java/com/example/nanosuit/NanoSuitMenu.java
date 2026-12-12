package com.example.nanosuit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Окно с одним отдельным слотом под нано-костюм (чип-имплант) + инвентарь игрока.
 * На клиенте окно имеет две вкладки: «слот» и «улучшения». Пока открыты улучшения, слоты скрыты
 * (hideSlots) и на них нельзя нажать.
 */
public class NanoSuitMenu extends AbstractContainerMenu {
    private final Container container;

    /** Только клиент: скрыть слоты, пока открыта вкладка улучшений. */
    private boolean hideSlots;

    public NanoSuitMenu(int id, Inventory inv) {
        super(NanoSuit.NANO_MENU.get(), id);
        final Player pl = inv.player;

        this.container = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (pl.level().isClientSide) return;

                boolean had = NanoData.hasSuit(pl);
                NanoData.setStack(pl, getItem(0));
                boolean has = NanoData.hasSuit(pl);

                // сняли костюм из слота - сразу выключаем костюм и пушку
                if (!has && NanoData.isActive(pl)) {
                    NanoData.setActive(pl, false);
                    NanoData.setCannon(pl, false);
                    SuitEffects.apply(pl, false);
                    if (pl instanceof ServerPlayer fsp) FlightLogic.shutdown(fsp);
                }
                // чип вживлён или извлечён: звук и синхронизация с анимацией вживления
                if (has != had && pl instanceof ServerPlayer sp) {
                    pl.level().playSound(null, pl.blockPosition(),
                            has ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.BEACON_DEACTIVATE,
                            SoundSource.PLAYERS, 0.8F, has ? 1.4F : 1.0F);
                    NetworkHandler.syncAnimated(sp);
                }
            }
        };
        if (!pl.level().isClientSide) {
            this.container.setItem(0, NanoData.getStack(pl));
        }

        this.addSlot(new Slot(container, 0, 80, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof NanoSuitItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean isActive() {
                return !hideSlots;
            }
        });

        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                this.addSlot(new TabSlot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++)
            this.addSlot(new TabSlot(inv, col, 8 + col * 18, 142));
    }

    /** Слот инвентаря, который прячется вместе с остальными на вкладке улучшений. */
    private class TabSlot extends Slot {
        TabSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean isActive() {
            return !hideSlots;
        }
    }

    public void setHideSlots(boolean hide) {
        this.hideSlots = hide;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack s = slot.getItem();
            result = s.copy();
            if (index == 0) {
                if (!this.moveItemStackTo(s, 1, this.slots.size(), true)) return ItemStack.EMPTY;
            } else if (s.getItem() instanceof NanoSuitItem) {
                if (!this.moveItemStackTo(s, 0, 1, false)) return ItemStack.EMPTY;
            } else {
                return ItemStack.EMPTY;
            }
            if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
