package com.malevolentgods.fourtwenty.tiedye;

import com.malevolentgods.fourtwenty.domain.tiedye.HippieRules;
import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * The Hippie Helper (specs/018-tie-dye-shack): while it's in either hand, every tie-dyed block placed is pinned to its square size, 1 x 1
 * to 5 x 5, rather than fitting itself to its neighbours (see {@link com.malevolentgods.fourtwenty.domain.tiedye.HippieRules}). Sneak
 * and scroll, or sneak and use it in the air, to change the size. Held in the main hand, a click places one block from the other hand.
 */
public class HippieHelperItem extends Item {
    public HippieHelperItem(Properties properties) { super(properties.stacksTo(1)); }

    public static int size(ItemStack helper) {
        Integer s = helper.get(ModDataComponents.HIPPIE_SIZE.get());
        return s == null ? HippieRules.START : HippieRules.clamp(s);
    }

    public static void setSize(ItemStack helper, int size) { helper.set(ModDataComponents.HIPPIE_SIZE.get(), HippieRules.clamp(size)); }

    /** The hand holding a Helper, main hand first, or null. */
    public static @Nullable InteractionHand helperHand(Player player) {
        for (InteractionHand hand : InteractionHand.values()) if (player.getItemInHand(hand).getItem() instanceof HippieHelperItem) return hand;
        return null;
    }

    /** The size a player's Helper pins blocks to, or 0 if they hold none. */
    public static int heldSize(Player player) {
        InteractionHand hand = helperHand(player);
        return hand == null ? 0 : size(player.getItemInHand(hand));
    }

    public static InteractionHand otherHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    /** In the main hand, a click places one tie-dyed block from the other hand (pinned, as the Helper's in hand). */
    @Override public @Nonnull InteractionResult useOn(@Nonnull UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        InteractionHand blocksHand = otherHand(context.getHand());
        ItemStack blocks = player.getItemInHand(blocksHand);
        if (!(blocks.getItem() instanceof TieDyeItem item)) {
            if (!context.getLevel().isClientSide()) player.displayClientMessage(Component.translatable("tiedye.fourtwenty.hippie.need_blocks"), true);
            return InteractionResult.PASS;
        }
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
        return item.place(new BlockPlaceContext(player, blocksHand, blocks, hit));
    }

    /** Sneak and use it in the air: the next size up, wrapping back to 1. */
    @Override public @Nonnull InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player, @Nonnull InteractionHand hand) {
        ItemStack helper = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(helper);
        if (!level.isClientSide()) {
            setSize(helper, HippieRules.scroll(size(helper), 1));
            player.displayClientMessage(heldLine(helper), true);
        }
        return InteractionResultHolder.sidedSuccess(helper, level.isClientSide());
    }

    public static Component sizeLine(ItemStack helper) { return Component.translatable("tiedye.fourtwenty.hippie.size", size(helper)); }

    /** The line kept on screen while a Helper is held: its size and how to change it. */
    public static Component heldLine(ItemStack helper) { return Component.translatable("tiedye.fourtwenty.hippie.held", size(helper)); }

    @Override public void appendHoverText(@Nonnull ItemStack stack, @Nonnull TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        tooltip.add(sizeLine(stack).copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tiedye.fourtwenty.hippie.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
