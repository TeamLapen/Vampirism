package de.teamlapen.vampirism.client.gui.components;

import de.teamlapen.vampirism.common.features.heritage.HeritageName;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Draws {@link HeritageName}s: ink blotted parts are covered completely, corrupted parts get stacked marks above and
 * below every letter (zalgo) that flicker every now and then.
 */
public final class HeritageNameRenderer {

    private static final int[][][] MARKS = {
            {{0, 0}}, {{0, 0}, {0, 1}}, {{0, 0}, {0, 1}, {0, 2}}, {{-1, 1}, {0, 0}, {1, 1}}, {{-1, 0}, {0, 1}, {1, 0}},
            {{-1, 0}, {0, 0}, {1, 0}}, {{-1, 1}, {0, 0}, {1, 0}, {2, 1}}, {{0, 0}, {1, 1}}, {{1, 0}, {0, 1}}
    };
    private static final int MIN_MARKS = 2;
    private static final int MAX_MARKS = 4;
    private static final int FLICKER_PERIOD = 3000;
    private static final int FLICKER_DURATION = 300;
    private static final int FLICKER_STEP = 60;
    private static final float FLICKER_CHANCE = 0.6f;

    private static final int BLOT_MARGIN = 10;
    private static final int BLOT_HEIGHT = 32;
    private static final byte BODY = 1;
    private static final byte RIM = 2;
    private static final byte SHEEN = 3;
    private static final Map<String, byte[][]> BLOT_CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, byte[][]> eldest) {
            return this.size() > 64;
        }
    };

    private HeritageNameRenderer() {
    }

    public static int width(Font font, HeritageName name) {
        int width = 0;
        for (HeritageName.Segment segment : name.segments()) {
            width += font.width(segment.text());
        }
        return width;
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, HeritageName name, int x, int y, int color, boolean shadow, Ink ink) {
        for (HeritageName.Segment segment : name.segments()) {
            int width = font.width(segment.text());
            switch (segment.effect()) {
                case NONE -> graphics.text(font, segment.text(), x, y, color, shadow);
                case CORRUPTED -> {
                    graphics.text(font, segment.text(), x, y, color, shadow);
                    drawCorruption(graphics, font, segment.text(), x, y, color, shadow);
                }
                case INK -> drawBlot(graphics, segment.text(), width, x, y, ink);
            }
            x += width;
        }
    }

    private static void drawCorruption(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color, boolean shadow) {
        int epoch = flickerEpoch(text);
        List<int[]> pixels = new ArrayList<>();
        int charX = x;
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            int advance = font.width(Character.toString(codePoint));
            if (!Character.isWhitespace(codePoint)) {
                Random random = new Random((text.hashCode() * 31L + i) * 31L + epoch);
                int centerX = charX + Math.max(1, (advance - 1) / 2);
                for (int direction : new int[]{-1, 1}) {
                    int edge = direction < 0 ? y - 1 : y + 8;
                    int count = MIN_MARKS + random.nextInt(MAX_MARKS - MIN_MARKS + 1);
                    for (int k = 0; k < count; k++) {
                        int[][] mark = MARKS[random.nextInt(MARKS.length)];
                        int offset = random.nextInt(3) - 1;
                        int height = 0;
                        for (int[] point : mark) {
                            pixels.add(new int[]{centerX + offset + point[0], edge + direction * point[1]});
                            height = Math.max(height, point[1]);
                        }
                        edge += direction * (height + 2);
                    }
                }
            }
            charX += advance;
            i += Character.charCount(codePoint);
        }
        if (shadow) {
            int shadowColor = (color & 0xFF000000) | ((color & 0xFCFCFC) >> 2);
            for (int[] pixel : pixels) {
                graphics.fill(pixel[0] + 1, pixel[1] + 1, pixel[0] + 2, pixel[1] + 2, shadowColor);
            }
        }
        for (int[] pixel : pixels) {
            graphics.fill(pixel[0], pixel[1], pixel[0] + 1, pixel[1] + 1, color);
        }
    }

    /**
     * @return 0 most of the time, a changing number during a short flicker that happens in some periods
     */
    private static int flickerEpoch(String text) {
        long now = Util.getMillis();
        Random random = new Random(now / FLICKER_PERIOD * 31L + text.hashCode());
        if (random.nextFloat() >= FLICKER_CHANCE) {
            return 0;
        }
        long start = random.nextInt(FLICKER_PERIOD - FLICKER_DURATION);
        long sinceStart = now % FLICKER_PERIOD - start;
        return sinceStart >= 0 && sinceStart < FLICKER_DURATION ? 1 + (int) (sinceStart / FLICKER_STEP) : 0;
    }

    private static void drawBlot(GuiGraphicsExtractor graphics, String text, int width, int x, int y, Ink ink) {
        byte[][] blot;
        synchronized (BLOT_CACHE) {
            blot = BLOT_CACHE.computeIfAbsent(text + '\0' + width, _ -> createBlot(text, width));
        }
        for (int row = 0; row < blot.length; row++) {
            int column = 0;
            while (column < blot[row].length) {
                byte type = blot[row][column];
                int end = column + 1;
                while (end < blot[row].length && blot[row][end] == type) {
                    end++;
                }
                if (type != 0) {
                    int blotX = x + column - BLOT_MARGIN;
                    int blotY = y - 1 + row - BLOT_MARGIN;
                    graphics.fill(blotX, blotY, x + end - BLOT_MARGIN, blotY + 1, ink.color(type));
                }
                column = end;
            }
        }
    }

    /**
     * Irregular blot built from overlapping blobs with a noisy edge, a few splatters and a drip.
     *
     * @return pixel types indexed by [row][column], offset by {@link #BLOT_MARGIN} relative to the text
     */
    private static byte[][] createBlot(String text, int width) {
        Random random = new Random(text.hashCode() * 31L + width);
        boolean[][] mask = new boolean[BLOT_HEIGHT][width + 2 * BLOT_MARGIN];
        List<double[]> blobs = new ArrayList<>();
        for (int i = 0; i < Math.max(4, width / 3); i++) {
            blobs.add(new double[]{random.nextDouble() * (width - 1), 2 + random.nextDouble() * 4, 1.6 + random.nextDouble() * 2.2});
        }
        for (int i = 0; i < Math.max(2, width / 6); i++) {
            blobs.add(new double[]{-1 + random.nextDouble() * (width + 1), random.nextBoolean() ? 0.5 : 7.5, 0.9 + random.nextDouble() * 0.6});
        }
        for (int x = -4; x < width + 4; x++) {
            for (int y = -4; y < 13; y++) {
                double field = 0;
                for (double[] blob : blobs) {
                    double dx = x - blob[0];
                    double dy = y - blob[1];
                    field += blob[2] * blob[2] / Math.max(0.01, dx * dx + dy * dy);
                }
                if (field > 0.75 + random.nextDouble() * 0.6) {
                    set(mask, x, y);
                }
            }
        }
        List<int[]> edge = new ArrayList<>();
        for (int x = -4; x < width + 4; x++) {
            for (int y = -4; y < 13; y++) {
                if (get(mask, x, y) && (!get(mask, x + 1, y) || !get(mask, x - 1, y) || !get(mask, x, y + 1) || !get(mask, x, y - 1))) {
                    edge.add(new int[]{x, y});
                }
            }
        }
        if (!edge.isEmpty()) {
            int splatters = 5 + random.nextInt(5);
            for (int i = 0; i < splatters; i++) {
                int[] from = edge.get(random.nextInt(edge.size()));
                int dx = random.nextInt(3) - 1;
                int dy = dx == 0 ? (random.nextBoolean() ? 1 : -1) : random.nextInt(3) - 1;
                int distance = 2 + random.nextInt(3);
                set(mask, from[0] + dx * distance, from[1] + dy * distance);
            }
            List<int[]> bottom = edge.stream().filter(point -> point[1] >= 6 && !get(mask, point[0], point[1] + 1)).toList();
            if (!bottom.isEmpty()) {
                int[] from = bottom.get(random.nextInt(bottom.size()));
                int length = 2 + random.nextInt(3);
                for (int k = 1; k <= length; k++) {
                    set(mask, from[0], from[1] + k);
                }
                set(mask, from[0] + 1, from[1] + length);
                set(mask, from[0], from[1] + length + 1);
            }
        }
        byte[][] types = new byte[BLOT_HEIGHT][width + 2 * BLOT_MARGIN];
        for (int row = 0; row < BLOT_HEIGHT; row++) {
            for (int column = 0; column < types[row].length; column++) {
                int x = column - BLOT_MARGIN;
                int y = row - BLOT_MARGIN;
                if (!get(mask, x, y)) {
                    continue;
                }
                boolean inner = get(mask, x + 1, y) && get(mask, x - 1, y) && get(mask, x, y + 1) && get(mask, x, y - 1);
                boolean sheen = get(mask, x - 1, y - 1) && !get(mask, x - 2, y - 2) && get(mask, x + 1, y + 1);
                types[row][column] = sheen ? SHEEN : inner ? BODY : RIM;
            }
        }
        return types;
    }

    private static boolean get(boolean[][] mask, int x, int y) {
        int row = y + BLOT_MARGIN;
        int column = x + BLOT_MARGIN;
        return row >= 0 && row < mask.length && column >= 0 && column < mask[row].length && mask[row][column];
    }

    private static void set(boolean[][] mask, int x, int y) {
        int row = y + BLOT_MARGIN;
        int column = x + BLOT_MARGIN;
        if (row >= 0 && row < mask.length && column >= 0 && column < mask[row].length) {
            mask[row][column] = true;
        }
    }

    /**
     * Ink colors, chosen to stay visible on the respective background.
     */
    public enum Ink {
        TOOLTIP(0xFF342854, 0xFF261A46, 0xFF685A96),
        PAPER(0xFF221A30, 0xFF140C22, 0xFF463C5C);

        private final int body;
        private final int rim;
        private final int sheen;

        Ink(int body, int rim, int sheen) {
            this.body = body;
            this.rim = rim;
            this.sheen = sheen;
        }

        private int color(byte type) {
            return switch (type) {
                case SHEEN -> this.sheen;
                case RIM -> this.rim;
                default -> this.body;
            };
        }
    }
}
