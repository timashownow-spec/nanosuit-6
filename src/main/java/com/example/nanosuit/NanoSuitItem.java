package com.example.nanosuit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Нано-костюм. Не надевается в обычные слоты брони, а кладётся в отдельный слот (клавиша N). */
public class NanoSuitItem extends Item {
    public NanoSuitItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.nanosuit.suit").withStyle(ChatFormatting.GREEN));
        tips.add(Component.translatable("tooltip.nanosuit.keys").withStyle(ChatFormatting.DARK_GREEN));
    }
}
