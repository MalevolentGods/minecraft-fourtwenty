package com.malevolentgods.fourtwenty.registry;

import com.malevolentgods.fourtwenty.domain.Climate;
import com.malevolentgods.fourtwenty.domain.Strain;
import com.malevolentgods.fourtwenty.domain.Traits;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components. A stack without a strain is Landrace, and one without traits is plain: Potency 2, Yield 2, Length 1. */
public final class ModDataComponents {
    private ModDataComponents() {}

    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "fourtwenty");

    /** The strain of seeds, buds and joints. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Strain>> STRAIN = COMPONENTS.register("strain",
            () -> DataComponentType.<Strain>builder().persistent(Strain.CODEC).networkSynchronized(Strain.STREAM_CODEC).build());

    /** A tie-dye look: a pattern in a colourway (specs/018-tie-dye-shack). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.malevolentgods.fourtwenty.tiedye.TieDye>> TIE_DYE = COMPONENTS.register("tie_dye",
            () -> DataComponentType.<com.malevolentgods.fourtwenty.tiedye.TieDye>builder().persistent(com.malevolentgods.fourtwenty.tiedye.TieDye.CODEC)
                    .networkSynchronized(com.malevolentgods.fourtwenty.tiedye.TieDye.STREAM_CODEC).build());

    /** The Hippie Helper's chosen square size, 1 to 5. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HIPPIE_SIZE = COMPONENTS.register("hippie_size",
            () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** The traits of seeds, buds and joints. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Traits>> TRAITS = COMPONENTS.register("traits",
            () -> DataComponentType.<Traits>builder().persistent(Traits.CODEC).networkSynchronized(Traits.STREAM_CODEC).build());

    /** On a Landrace seed: the climate it picked up, which a Pheno Chamber settles into a biome strain. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Climate>> CLIMATE = COMPONENTS.register("climate",
            () -> DataComponentType.<Climate>builder().persistent(Climate.CODEC).networkSynchronized(Climate.STREAM_CODEC).build());

    /** What a pipe is loaded with: buds of one strain, used one per hit. */
    public record PipeLoad(Strain strain, int buds, Traits traits) {
        public static final int CAPACITY = 16;
        public static final Codec<PipeLoad> CODEC = RecordCodecBuilder.create(i -> i.group(
                Strain.CODEC.fieldOf("strain").forGetter(PipeLoad::strain),
                Codec.intRange(0, CAPACITY).fieldOf("buds").forGetter(PipeLoad::buds),
                Traits.CODEC.optionalFieldOf("traits", Traits.DEFAULT).forGetter(PipeLoad::traits)).apply(i, PipeLoad::new));
        public static final StreamCodec<ByteBuf, PipeLoad> STREAM_CODEC = StreamCodec.composite(
                Strain.STREAM_CODEC, PipeLoad::strain, ByteBufCodecs.VAR_INT, PipeLoad::buds, Traits.STREAM_CODEC, PipeLoad::traits, PipeLoad::new);
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PipeLoad>> PIPE_LOAD = COMPONENTS.register("pipe_load",
            () -> DataComponentType.<PipeLoad>builder().persistent(PipeLoad.CODEC).networkSynchronized(PipeLoad.STREAM_CODEC).build());

    /** A Kush Suit piece, the Blazer or a Dab Cell: its BI, the terpene colours in its slots (by code), and the Blazer's mode. */
    public record GearState(int charge, java.util.List<String> terps, int mode) {
        public static final GearState EMPTY = new GearState(0, java.util.List.of(), 0);
        public static final Codec<GearState> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("charge", 0).forGetter(GearState::charge),
                Codec.STRING.listOf().optionalFieldOf("terps", java.util.List.of()).forGetter(GearState::terps),
                Codec.INT.optionalFieldOf("mode", 0).forGetter(GearState::mode)).apply(i, GearState::new));
        public static final StreamCodec<ByteBuf, GearState> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, GearState::charge, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8)), GearState::terps,
                ByteBufCodecs.VAR_INT, GearState::mode, GearState::new);

        public GearState { terps = java.util.List.copyOf(terps); }

        public GearState withCharge(int value) { return new GearState(value, terps, mode); }

        public GearState withTerps(java.util.List<String> value) { return new GearState(charge, value, mode); }

        public GearState withMode(int value) { return new GearState(charge, terps, value); }
    }

    /** The Inspoweedometer's reference Wick, set by sneak-using one. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> METER_REFERENCE = COMPONENTS.register("meter_reference",
            () -> DataComponentType.<net.minecraft.core.GlobalPos>builder().persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GearState>> GEAR = COMPONENTS.register("gear",
            () -> DataComponentType.<GearState>builder().persistent(GearState.CODEC).networkSynchronized(GearState.STREAM_CODEC).build());
    /** A Pave Pen's settings and what it carries: the road tier and shape it lays, its BI, and roads already paid for in smooth stone and gold. */
    public record PenState(int target, int shape, int charge, int stone, int gold) {
        public static final PenState DEFAULT = new PenState(1, 0, 0, 0, 0);
        public static final Codec<PenState> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 3).optionalFieldOf("target", 1).forGetter(PenState::target),
                Codec.intRange(0, 2).optionalFieldOf("shape", 0).forGetter(PenState::shape),
                Codec.INT.optionalFieldOf("charge", 0).forGetter(PenState::charge),
                Codec.INT.optionalFieldOf("stone", 0).forGetter(PenState::stone),
                Codec.INT.optionalFieldOf("gold", 0).forGetter(PenState::gold)).apply(i, PenState::new));
        public static final StreamCodec<ByteBuf, PenState> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, PenState::target, ByteBufCodecs.VAR_INT, PenState::shape, ByteBufCodecs.VAR_INT, PenState::charge,
                ByteBufCodecs.VAR_INT, PenState::stone, ByteBufCodecs.VAR_INT, PenState::gold, PenState::new);

        public PenState withCharge(int value) { return new PenState(target, shape, value, stone, gold); }

        public PenState withCredit(int stone, int gold) { return new PenState(target, shape, charge, stone, gold); }

        public PenState withMode(int target, int shape) { return new PenState(target, shape, charge, stone, gold); }
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PenState>> PEN = COMPONENTS.register("pave_pen",
            () -> DataComponentType.<PenState>builder().persistent(PenState.CODEC).networkSynchronized(PenState.STREAM_CODEC).build());

    public static Strain strain(ItemStack stack) {
        Strain s = stack.get(STRAIN.get());
        return s == null ? Strain.LANDRACE : s;
    }

    public static Traits traits(ItemStack stack) {
        Traits t = stack.get(TRAITS.get());
        return t == null ? Traits.DEFAULT : t;
    }

    /** The stack carrying the traits (rated 2 is stored as no component, so plain stacks still stack with it). */
    public static ItemStack withTraits(ItemStack stack, Traits traits) {
        if (traits.equals(Traits.DEFAULT)) stack.remove(TRAITS.get());
        else stack.set(TRAITS.get(), traits);
        return stack;
    }

    /** The stack bred like {@code parent}: same strain, same traits. */
    public static ItemStack bredFrom(ItemStack stack, ItemStack parent) {
        return withTraits(withStrain(stack, strain(parent)), traits(parent));
    }

    /** A copy of the stack carrying the strain (Landrace is stored as no component, so plain stacks still stack with it). */
    public static ItemStack withStrain(ItemStack stack, Strain strain) {
        if (strain == Strain.LANDRACE) stack.remove(STRAIN.get());
        else stack.set(STRAIN.get(), strain);
        return stack;
    }
}
