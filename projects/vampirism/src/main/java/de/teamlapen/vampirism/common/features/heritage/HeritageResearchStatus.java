package de.teamlapen.vampirism.common.features.heritage;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Research progress of the heritage book on a lectern, as shown to the players around it. Attached to the lectern and
 * only changes with the completed steps, so it is rarely synced.
 *
 * @param step   completed steps out of {@link #STEPS}
 * @param active false while the research is paused because bookshelves are missing
 */
public record HeritageResearchStatus(int step, boolean active) {

    public static final int STEPS = 10;
    public static final StreamCodec<ByteBuf, HeritageResearchStatus> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HeritageResearchStatus::step,
            ByteBufCodecs.BOOL, HeritageResearchStatus::active,
            HeritageResearchStatus::new
    );
}
