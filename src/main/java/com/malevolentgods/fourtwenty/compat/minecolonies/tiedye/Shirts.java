package com.malevolentgods.fourtwenty.compat.minecolonies.tiedye;

import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import com.malevolentgods.fourtwenty.tiedye.TieDye;
import com.malevolentgods.fourtwenty.tiedye.TieDyeShirtItem;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.core.entity.citizen.EntityCitizen;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

/**
 * Colonists' tie-dyed shirts (specs/018-tie-dye-shack FR-016, research R7). A member of a colony right-clicks one of its colonists
 * with a shirt to put it on them (a shirt they already wore comes back); sneak and right-click with an empty hand to take it back.
 * Shirts are kept by colony and citizen in {@link TieDyeSavedData}, dropped where a colonist dies, and sent to the players who can see
 * the colonist (optional channel). Cosmetic only.
 */
public final class Shirts {
    private Shirts() {}

    /** A colonist's shirt look, or none, for the players tracking them. */
    public record Payload(int entity, Optional<TieDye> shirt) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("fourtwenty", "shirt"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::entity,
                ByteBufCodecs.optional(TieDye.STREAM_CODEC), Payload::shirt, Payload::new);

        @Override public @Nonnull Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Set on the client by the shirt layer. */
    public static Consumer<Payload> clientHandler = p -> {};
    /** Whether the client knows the colonist with this entity id wears a shirt (so a sneak-click there is ours). */
    public static IntPredicate clientWears = id -> false;

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional().playToClient(Payload.TYPE, Payload.CODEC,
                (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload))));
        NeoForge.EVENT_BUS.addListener(Shirts::interact);
        NeoForge.EVENT_BUS.addListener(Shirts::startTracking);
        NeoForge.EVENT_BUS.addListener(Shirts::death);
    }

    private static Map<Integer, ItemStack> shirts(ServerLevel level, ICitizenData data) {
        return TieDyeSavedData.get((ServerLevel) data.getColony().getWorld()).shirts(data.getColony().getID());
    }

    private static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof EntityCitizen citizen)) return;
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        boolean giving = held.getItem() instanceof TieDyeShirtItem && held.has(ModDataComponents.TIE_DYE.get());
        boolean taking = held.isEmpty() && player.isShiftKeyDown();
        if (!giving && !taking) return;
        if (player.level().isClientSide()) {
            if (giving || clientWears.test(citizen.getId())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        ICitizenData data = citizen.getCitizenData();
        if (data == null || data.getColony() == null || !(player.level() instanceof ServerLevel level)) return;
        Map<Integer, ItemStack> shirts = shirts(level, data);
        if (taking && !shirts.containsKey(data.getId())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!data.getColony().getPermissions().isColonyMember(player)) {
            player.displayClientMessage(Component.translatable("tiedye.fourtwenty.shirt.not_yours"), true);
            return;
        }
        ItemStack old;
        if (giving) {
            old = shirts.put(data.getId(), held.copyWithCount(1));
            if (!player.getAbilities().instabuild) held.shrink(1);
            player.displayClientMessage(Component.translatable("tiedye.fourtwenty.shirt.given", data.getName()), true);
        } else {
            old = shirts.remove(data.getId());
            player.displayClientMessage(Component.translatable("tiedye.fourtwenty.shirt.taken", data.getName()), true);
        }
        if (old != null && !old.isEmpty() && !player.getInventory().add(old)) player.drop(old, false);
        TieDyeSavedData.get((ServerLevel) data.getColony().getWorld()).setDirty();
        send(citizen, look(shirts.get(data.getId())));
    }

    private static Optional<TieDye> look(ItemStack shirt) {
        return shirt == null || shirt.isEmpty() ? Optional.empty() : Optional.ofNullable(shirt.get(ModDataComponents.TIE_DYE.get()));
    }

    /** A colonist who dies drops their shirt where they fall. */
    private static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof EntityCitizen citizen) || !(citizen.level() instanceof ServerLevel level)) return;
        ICitizenData data = citizen.getCitizenData();
        if (data == null || data.getColony() == null) return;
        ItemStack shirt = shirts(level, data).remove(data.getId());
        if (shirt == null || shirt.isEmpty()) return;
        TieDyeSavedData.get((ServerLevel) data.getColony().getWorld()).setDirty();
        citizen.spawnAtLocation(shirt);
        send(citizen, Optional.empty());
    }

    private static void startTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer viewer) || !viewer.connection.hasChannel(Payload.TYPE)
                || !(event.getTarget() instanceof EntityCitizen citizen) || !(citizen.level() instanceof ServerLevel level)) return;
        ICitizenData data = citizen.getCitizenData();
        if (data == null || data.getColony() == null) return;
        Optional<TieDye> look = look(shirts(level, data).get(data.getId()));
        if (look.isPresent()) viewer.connection.send(new Payload(citizen.getId(), look));
    }

    private static void send(Entity citizen, Optional<TieDye> look) {
        if (!(citizen.level() instanceof ServerLevel level)) return;
        var payload = new Payload(citizen.getId(), look);
        for (ServerPlayer viewer : level.getChunkSource().chunkMap.getPlayers(citizen.chunkPosition(), false)) {
            if (viewer.connection.hasChannel(Payload.TYPE)) viewer.connection.send(payload);
        }
    }
}
