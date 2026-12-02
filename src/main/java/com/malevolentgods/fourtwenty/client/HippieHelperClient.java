package com.malevolentgods.fourtwenty.client;

import com.malevolentgods.fourtwenty.domain.tiedye.HippieRules;
import com.malevolentgods.fourtwenty.tiedye.HippieHelperItem;
import com.malevolentgods.fourtwenty.tiedye.HippieNetwork;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/** The Hippie Helper on the client: sneak and scroll picks its size, and while it's held its size and how to change it stay on screen. */
@EventBusSubscriber(modid = "fourtwenty", value = Dist.CLIENT)
public final class HippieHelperClient {
    private HippieHelperClient() {}

    private static int ticks;

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.screen != null || !player.isShiftKeyDown() || event.getScrollDeltaY() == 0) return;
        var hand = HippieHelperItem.helperHand(player);
        if (hand == null) return;
        event.setCanceled(true);
        var helper = player.getItemInHand(hand);
        int size = HippieRules.scroll(HippieHelperItem.size(helper), event.getScrollDeltaY() > 0 ? 1 : -1);
        HippieHelperItem.setSize(helper, size);
        HippieNetwork.send(size);
        player.displayClientMessage(HippieHelperItem.heldLine(helper), true);
        ticks = 0;
    }

    /** Re-shows the hint over the hotbar before it fades, for as long as a Helper is held. */
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.screen != null) return;
        var hand = HippieHelperItem.helperHand(player);
        if (hand == null) { ticks = 0; return; }
        if (ticks++ % 30 == 0) player.displayClientMessage(HippieHelperItem.heldLine(player.getItemInHand(hand)), true);
    }
}
