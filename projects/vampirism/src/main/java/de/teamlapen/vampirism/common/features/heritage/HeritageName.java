package de.teamlapen.vampirism.common.features.heritage;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/**
 * Display name of a predefined heritage member. In the definition, text in square brackets is covered by an ink blot
 * and text in curly braces is corrupted, e.g. {@code "[Aldous], brother of Martha"} or {@code "The {Mother}"}.
 */
public record HeritageName(List<Segment> segments) {

    public static final StreamCodec<ByteBuf, HeritageName> STREAM_CODEC = Segment.STREAM_CODEC.apply(ByteBufCodecs.list()).map(HeritageName::new, HeritageName::segments);
    /**
     * Name of a member that only marks the lost history at the top of a heritage
     */
    public static final HeritageName EMPTY = new HeritageName(List.of());

    public HeritageName {
        segments = List.copyOf(segments);
    }

    public static HeritageName literal(String text) {
        return new HeritageName(List.of(new Segment(text, Effect.NONE)));
    }

    /**
     * @throws IllegalArgumentException if the markup is unbalanced, nested or empty
     */
    public static HeritageName parse(String text) {
        List<Segment> segments = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        Effect effect = Effect.NONE;
        for (char c : text.toCharArray()) {
            Effect opened = Effect.byOpening(c);
            Effect closed = Effect.byClosing(c);
            if (opened != null) {
                if (effect != Effect.NONE) {
                    throw new IllegalArgumentException("Nested '" + c + "' in heritage name \"" + text + "\"");
                }
                addSegment(segments, current, effect);
                effect = opened;
            } else if (closed != null) {
                if (effect != closed) {
                    throw new IllegalArgumentException("Unexpected '" + c + "' in heritage name \"" + text + "\"");
                }
                if (current.isEmpty()) {
                    throw new IllegalArgumentException("Empty markup in heritage name \"" + text + "\"");
                }
                addSegment(segments, current, effect);
                effect = Effect.NONE;
            } else {
                current.append(c);
            }
        }
        if (effect != Effect.NONE) {
            throw new IllegalArgumentException("Unclosed markup in heritage name \"" + text + "\"");
        }
        addSegment(segments, current, effect);
        return new HeritageName(segments);
    }

    private static void addSegment(List<Segment> segments, StringBuilder text, Effect effect) {
        if (!text.isEmpty()) {
            segments.add(new Segment(text.toString(), effect));
            text.setLength(0);
        }
    }

    public boolean isEmpty() {
        return this.segments.isEmpty();
    }

    /**
     * @return the name without markup, including the text hidden by ink blots
     */
    public String plain() {
        return this.segments.stream().map(Segment::text).collect(Collectors.joining());
    }

    public record Segment(String text, Effect effect) {
        public static final StreamCodec<ByteBuf, Segment> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Segment::text,
                Effect.STREAM_CODEC, Segment::effect,
                Segment::new
        );
    }

    public enum Effect {
        NONE(null, null),
        INK('[', ']'),
        CORRUPTED('{', '}');

        private static final IntFunction<Effect> BY_ID = ByIdMap.continuous(Effect::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
        public static final StreamCodec<ByteBuf, Effect> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Effect::ordinal);

        private final @Nullable Character opening;
        private final @Nullable Character closing;

        Effect(@Nullable Character opening, @Nullable Character closing) {
            this.opening = opening;
            this.closing = closing;
        }

        private static @Nullable Effect byOpening(char c) {
            for (Effect effect : values()) {
                if (effect.opening != null && effect.opening == c) {
                    return effect;
                }
            }
            return null;
        }

        private static @Nullable Effect byClosing(char c) {
            for (Effect effect : values()) {
                if (effect.closing != null && effect.closing == c) {
                    return effect;
                }
            }
            return null;
        }
    }
}
