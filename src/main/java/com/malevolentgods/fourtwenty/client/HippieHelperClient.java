package com.malevolentgods.fourtwenty.client;

import com.malevolentgods.fourtwenty.domain.tiedye.HippieRules;
import com.malevolentgods.fourtwenty.tiedye.HippieHelperItem;
import com.malevolentgods.fourtwenty.tiedye.HippieNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import javax.annotation.Nullable;

/** The Hippie Helper on the client: sneak and scroll picks the square's size, and an outline shows where the square would go. */
@EventBusSubscriber(modid = "fourtwenty", value = Dist.CLIENT)
public final class HippieHelperClient {
    private HippieHelperClient() {}

    static @Nullable InteractionHand helperHand() {
        var player = Minecraft.getInstance().player;
        if (player == null) return null;
        for (InteractionHand hand : InteractionHand.values()) if (player.getItemInHand(hand).getItem() instanceof HippieHelperItem) return hand;
        return null;
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        InteractionHand hand = helperHand();
        if (player == null || mc.screen != null || hand == null || !player.isShiftKeyDown() || event.getScrollDeltaY() == 0) return;
        event.setCanceled(true);
        var helper = player.getItemInHand(hand);
        int size = HippieRules.scroll(HippieHelperItem.size(helper), event.getScrollDeltaY() > 0 ? 1 : -1);
        HippieHelperItem.setSize(helper, size);
        HippieNetwork.send(size);
        player.displayClientMessage(HippieHelperItem.sizeLine(helper), true);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        var mc = Minecraft.getInstance();
        InteractionHand hand = helperHand();
        if (mc.player == null || mc.level == null || hand == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        var preview = HippieHelperItem.preview(mc.level, mc.player, HippieHelperItem.otherHand(hand), hit);
        if (preview == null) return;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lines());
        // the whole square the block joins, faintly, and the block itself brighter
        AABB square = new AABB(preview.square().get(0)).minmax(new AABB(preview.square().get(preview.square().size() - 1)));
        LevelRenderer.renderLineBox(pose, lines, square.inflate(0.01).move(-camera.x, -camera.y, -camera.z), 0.55f, 1f, 0.55f, 0.8f);
        LevelRenderer.renderLineBox(pose, lines, new AABB(preview.at()).inflate(-0.03).move(-camera.x, -camera.y, -camera.z), 1f, 1f, 1f, 0.9f);
        buffers.endBatch(RenderType.lines());
    }
}
