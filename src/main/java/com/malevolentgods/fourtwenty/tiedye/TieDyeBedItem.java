package com.malevolentgods.fourtwenty.tiedye;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nonnull;
import java.util.List;

/** A tie-dyed Fancy Bed's item: places both halves like any bed, and names its pattern and colourway as {@link TieDyeItem} does. */
public class TieDyeBedItem extends BedItem {
    public TieDyeBedItem(Block block, Properties properties) { super(block, properties); }

    @Override public void appendHoverText(@Nonnull ItemStack stack, @Nonnull TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        TieDyeItem.lookLines(stack, tooltip);
    }
}
