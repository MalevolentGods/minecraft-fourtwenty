package com.malevolentgods.fourtwenty.tiedye;

import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * A tie-dyed block's item: its tooltip names the pattern and the colourway. Neither names a colour, so nothing here teaches one
 * (specs/018-tie-dye-shack FR-007).
 */
public class TieDyeItem extends BlockItem {
    public TieDyeItem(Block block, Properties properties) { super(block, properties); }

    @Override public void appendHoverText(@Nonnull ItemStack stack, @Nonnull TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        lookLines(stack, tooltip);
    }

    /** A tie-dyed thing's tooltip: its pattern, its colourway, and the biggest square it spreads across. */
    public static void lookLines(ItemStack stack, List<Component> tooltip) {
        TieDye look = stack.get(ModDataComponents.TIE_DYE.get());
        if (look == null) return;
        tooltip.add(Component.translatable("tiedye.fourtwenty.pattern." + look.pattern()).withStyle(ChatFormatting.GRAY));
        tooltip.add(colourwayName(look.colourway()).copy().withStyle(ChatFormatting.GRAY));
        if (look.square() > 1) tooltip.add(Component.translatable("tiedye.fourtwenty.square", look.square()).withStyle(ChatFormatting.DARK_GRAY));
    }

    /**
     * A colourway's name. A preset's name names a palette, never a colour, so everyone sees it; picked colours are listed by their
     * terpenes' names, which hide themselves from a holder who hasn't caught them (research R6).
     */
    public static Component colourwayName(String id) {
        if (Colourways.all().containsKey(id)) return Component.translatable("tiedye.fourtwenty.colourway." + id);
        var out = Component.empty();
        var codes = Colourways.get(id).colours();
        for (int i = 0; i < codes.size(); i++) {
            if (i > 0) out.append(", ");
            out.append(colourName(codes.get(i)));
        }
        return out;
    }

    /** One colour's name as its terpene shows it: the real name to a holder who caught it, its "undiscovered" name otherwise. */
    public static Component colourName(String code) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fourtwenty", "terpene_" + code));
        return item.getName(new ItemStack(item));
    }
}
