package com.malevolentgods.fourtwenty.tiedye;

import com.malevolentgods.fourtwenty.domain.tiedye.SquareFit;
import com.malevolentgods.fourtwenty.domain.tiedye.TieDyeRules;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A tie-dye look (specs/018-tie-dye-shack, contracts/tie-dye-data.md): a pattern (0-7) in a colourway, and the biggest square
 * (1-5 blocks a side) it spreads across, which the Shack's level sets when it's dyed. The `fourtwenty:tie_dye` item component; placed
 * blocks keep the pattern in their state and the rest in their block entity. Items from before squares had a size spread up to 5x5.
 */
public record TieDye(int pattern, String colourway, int square) {
    public static final Codec<TieDye> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, TieDyeRules.PATTERNS.size() - 1).fieldOf("pattern").forGetter(TieDye::pattern),
            Codec.STRING.fieldOf("colourway").forGetter(TieDye::colourway),
            Codec.intRange(1, SquareFit.MAX).optionalFieldOf("square", SquareFit.MAX).forGetter(TieDye::square)).apply(i, TieDye::new));
    public static final StreamCodec<ByteBuf, TieDye> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TieDye::pattern, ByteBufCodecs.STRING_UTF8, TieDye::colourway, ByteBufCodecs.VAR_INT, TieDye::square, TieDye::new);

    public TieDye {
        pattern = Math.max(0, Math.min(TieDyeRules.PATTERNS.size() - 1, pattern));
        square = Math.max(1, Math.min(SquareFit.MAX, square));
    }

    /** A look that spreads across squares up to 5x5. */
    public TieDye(int pattern, String colourway) { this(pattern, colourway, SquareFit.MAX); }
}
