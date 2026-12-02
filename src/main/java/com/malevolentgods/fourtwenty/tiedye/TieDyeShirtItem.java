package com.malevolentgods.fourtwenty.tiedye;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * A tie-dyed shirt (specs/018-tie-dye-shack FR-016, research R7): right-click a colonist of your colony with it and they wear it; sneak
 * and right-click them with an empty hand to take it back. Cosmetic only.
 */
public class TieDyeShirtItem extends Item {
    public TieDyeShirtItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override public void appendHoverText(@Nonnull ItemStack stack, @Nonnull TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        TieDyeItem.lookLines(stack, tooltip);
        tooltip.add(Component.translatable("tiedye.fourtwenty.shirt.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
