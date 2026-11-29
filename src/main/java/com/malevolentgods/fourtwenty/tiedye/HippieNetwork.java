package com.malevolentgods.fourtwenty.tiedye;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import javax.annotation.Nonnull;

/** Sneak-scrolling with a Hippie Helper tells the server its new square size. */
public final class HippieNetwork {
    private HippieNetwork() {}

    public record SetSize(int size) implements CustomPacketPayload {
        public static final Type<SetSize> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("fourtwenty", "hippie_size"));
        public static final StreamCodec<ByteBuf, SetSize> CODEC = ByteBufCodecs.VAR_INT.map(SetSize::new, SetSize::size);

        @Override public @Nonnull Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToServer(SetSize.TYPE, SetSize.CODEC,
                (m, ctx) -> ctx.enqueueWork(() -> {
                    if (!(ctx.player() instanceof ServerPlayer player)) return;
                    for (InteractionHand hand : InteractionHand.values()) {
                        var stack = player.getItemInHand(hand);
                        if (stack.getItem() instanceof HippieHelperItem) { HippieHelperItem.setSize(stack, m.size()); return; }
                    }
                })));
    }

    public static void send(int size) { PacketDistributor.sendToServer(new SetSize(size)); }
}
