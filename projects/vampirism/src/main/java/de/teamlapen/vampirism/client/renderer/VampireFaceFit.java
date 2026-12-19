package de.teamlapen.vampirism.client.renderer;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Picks eye and fang overlays that fit the front face of a skin.
 */
public final class VampireFaceFit {

    private static final int SIZE = 8;
    private static final int SKIN_TOLERANCE = 40;
    private static final int FEATURE_THRESHOLD = 60;
    private static final double MIN_SKIN_SHARE = 0.3;
    private static final int HAIR_TOLERANCE = 45;
    private static final int UNIFORM_TOLERANCE = 40;
    private static final int MIN_CONTRAST = 80;

    // overlay for an iris of the given width and height
    private static final String[][] EYES = {{"eyes1", "eyes5"}, {"eyes7", "eyes8"}};
    private static final Box UNSURE_EYE = new Box(-1, -1, 0, 0);
    private static final Result UNSURE = new Result(new Overlay("", 0, 0), null);

    private VampireFaceFit() {
    }

    public record Overlay(String type, int x, int y) {
    }

    public record Result(Overlay eye, @Nullable Overlay fang) {
    }

    private record Box(int x, int y, int width, int height) {
    }

    /**
     * @param base       ARGB pixels of the face layer, indexed [y][x]
     * @param hat        ARGB pixels of the hat layer, indexed [y][x]
     * @param fangsRight the three wide fangs on plain skin have no middle: whether they sit right of it, for variety
     * @return nothing if no overlay fits clearly
     */
    public static Optional<Result> fit(int[][] base, int[][] hat, boolean fangsRight) {
        Result result = fitLayers(base, hat, fangsRight);
        // eyes drawn on the face under the hat layer are still visible for players who hide their hat layer
        if (result == null) result = fitLayers(base, new int[SIZE][SIZE], fangsRight);
        return Optional.ofNullable(result == UNSURE ? null : result);
    }

    /**
     * @return null if there is no eye, {@link #UNSURE} if there is no clear one
     */
    private static @Nullable Result fitLayers(int[][] base, int[][] hat, boolean fangsRight) {
        int[][] face = new int[SIZE][SIZE];
        boolean[][] covered = new boolean[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                covered[y][x] = (hat[y][x] >>> 24) >= 128;
                face[y][x] = covered[y][x] ? hat[y][x] : base[y][x];
            }
        }
        boolean[][] hair = hair(face);
        int skin = skinColor(face, covered, hair);
        if (skin == 0) return null;
        boolean[][] feature = new boolean[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                feature[y][x] = !covered[y][x] && distance(face[y][x], skin) > FEATURE_THRESHOLD;
            }
        }
        int[][] left = eyeView(face, covered, false);
        // dark eyes often touch dark hair, so hair only gets in the way when nothing else is found
        Box eye = findEye(left, feature, new boolean[SIZE][SIZE], covered, skin);
        if (eye == null) eye = findEye(left, feature, hair, covered, skin);
        if (eye == null) return null;
        if (eye == UNSURE_EYE) return UNSURE;
        Box iris = belowLash(left, eye);
        if (iris == null) {
            iris = iris(left, eye);
            // eyes looking sideways: a mirrored iris would land on the white of the other eye
            if (eye.width == 2 && iris.width == 1 && iris(eyeView(face, covered, true), eye).x != iris.x) {
                iris = new Box(eye.x, iris.y, 2, iris.height);
            }
        }
        int fangRow = Math.max(eye.y + eye.height, iris.y + iris.height) + 1;
        return new Result(new Overlay(EYES[iris.width - 1][iris.height - 1], iris.x, iris.y), fangs(feature, covered, fangRow, fangsRight));
    }

    /**
     * One eye in the coordinates of the left one, with the other eye filling in where the hat layer covers it
     */
    private static int[][] eyeView(int[][] face, boolean[][] covered, boolean right) {
        int[][] view = new int[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int own = right ? SIZE - 1 - x : x;
                view[y][x] = covered[y][own] ? face[y][SIZE - 1 - own] : face[y][own];
            }
        }
        return view;
    }

    /**
     * The most common colour of the lower face, leaving out hair, if it is common enough to be the skin; otherwise 0
     */
    private static int skinColor(int[][] face, boolean[][] covered, boolean[][] hair) {
        List<Integer> pixels = new ArrayList<>();
        for (int y = 3; y < SIZE; y++) {
            for (int x = 1; x < SIZE - 1; x++) {
                if (!covered[y][x] && !hair[y][x]) pixels.add(face[y][x]);
            }
        }
        int[] common = mostCommon(pixels, SKIN_TOLERANCE);
        return pixels.size() < 4 || common[1] < pixels.size() * MIN_SKIN_SHARE ? 0 : common[0] | 0xFF000000;
    }

    /**
     * Pixels in the most common colour of the top two rows that are connected to the top or the sides of the face.
     * If that colour reaches the cheeks or the chin, it is the colour of the whole head, not hair.
     */
    private static boolean[][] hair(int[][] face) {
        boolean[][] hair = new boolean[SIZE][SIZE];
        List<Integer> top = new ArrayList<>();
        for (int i = 0; i < 2 * SIZE; i++) top.add(face[i / SIZE][i % SIZE]);
        int[] common = mostCommon(top, HAIR_TOLERANCE);
        if (common[1] < SIZE) return hair;
        for (int i = 0; i < SIZE; i++) {
            fillHair(face, hair, common[0], i, 0);
            fillHair(face, hair, common[0], 0, i);
            fillHair(face, hair, common[0], SIZE - 1, i);
        }
        for (int y = 5; y < SIZE; y++) {
            if (hair[y][3] || hair[y][4]) return new boolean[SIZE][SIZE];
        }
        return hair;
    }

    private static void fillHair(int[][] face, boolean[][] hair, int color, int x, int y) {
        if (x < 0 || y < 0 || x >= SIZE || y >= SIZE || hair[y][x] || distance(face[y][x], color) > HAIR_TOLERANCE) return;
        hair[y][x] = true;
        fillHair(face, hair, color, x + 1, y);
        fillHair(face, hair, color, x - 1, y);
        fillHair(face, hair, color, x, y + 1);
        fillHair(face, hair, color, x, y - 1);
    }

    /**
     * @return the colour with the most others within the tolerance, and their number
     */
    private static int[] mostCommon(List<Integer> colors, int tolerance) {
        int[] best = {0, 0};
        for (int c : colors) {
            int count = (int) colors.stream().filter(o -> distance(c, o) <= tolerance).count();
            if (count > best[1]) best = new int[]{c, count};
        }
        return best;
    }

    /**
     * @return the eye, null if there is none, {@link #UNSURE_EYE} if it is not clear enough
     */
    private static @Nullable Box findEye(int[][] face, boolean[][] feature, boolean[][] hair, boolean[][] covered, int skin) {
        // pixels in the eye columns that differ from the skin on both sides of the face. Where the hat layer hides one
        // eye, the other one decides, as long as some of the eye shows on both sides.
        boolean[][] mirrored = new boolean[SIZE][3];
        boolean[][] anchor = new boolean[SIZE][3];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 1; x <= 2; x++) {
                int r = SIZE - 1 - x;
                anchor[y][x] = feature[y][x] && feature[y][r] && !hair[y][x] && !hair[y][r];
                mirrored[y][x] = anchor[y][x] || feature[y][x] && covered[y][r] || covered[y][x] && feature[y][r];
            }
        }
        List<Box> eyes = new ArrayList<>();
        double contrast = 0;
        boolean[][] seen = new boolean[SIZE][3];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 1; x <= 2; x++) {
                if (!mirrored[y][x] || seen[y][x]) continue;
                List<int[]> pixels = new ArrayList<>();
                collect(mirrored, seen, x, y, pixels);
                if (pixels.stream().noneMatch(p -> anchor[p[1]][p[0]])) continue;
                // two rows at a time from the bottom up: lashes, brows or hair sit on top of the eye, a blush below it
                Box all = bounds(pixels);
                for (int top = Math.max(all.y, all.y + all.height - 2); top >= all.y; top--) {
                    int from = top;
                    List<int[]> part = pixels.stream().filter(p -> p[1] == from || p[1] == from + 1).toList();
                    Box box = bounds(part);
                    if (part.isEmpty() || box.y < 2 || box.y + box.height > SIZE - 1 || continuesInwards(face, box)) continue;
                    eyes.add(box);
                    contrast = part.stream().mapToDouble(p -> distance(face[p[1]][p[0]], skin)).average().orElseThrow();
                    break;
                }
            }
        }
        if (eyes.isEmpty()) return null;
        // a wrong overlay is worse than none: two places that could be the eye, or an eye that barely differs from the skin
        return eyes.size() > 1 || contrast < MIN_CONTRAST ? UNSURE_EYE : eyes.getFirst();
    }

    /**
     * A dark lash line from the edge of the face to the inner corner of the eye: the eye is the inner pixel below it
     */
    private static @Nullable Box belowLash(int[][] face, Box eye) {
        int line = eye.y + eye.height - 1;
        if (eye.x + eye.width != 3 || line > SIZE - 3) return null;
        int lash = face[line][2], below = face[line + 1][2];
        if (distance(face[line][0], lash) > UNIFORM_TOLERANCE || distance(face[line][1], lash) > UNIFORM_TOLERANCE) return null;
        return distance(below, lash) > UNIFORM_TOLERANCE && luminance(below) > luminance(lash) ? new Box(2, line + 1, 1, 1) : null;
    }

    /**
     * The coloured part of the eye, one column wide: per row the inner pixel unless only that one is white;
     * rows in one colour across the eye don't count. If no row counts, the eye stays whole.
     */
    private static Box iris(int[][] face, Box eye) {
        int outer = eye.x, inner = eye.x + eye.width - 1;
        int[] column = new int[eye.height]; // per row: the iris column, or -1
        for (int i = 0; i < eye.height; i++) {
            int o = face[eye.y + i][outer], n = face[eye.y + i][inner];
            if (eye.width == 1) column[i] = isWhite(n) ? -1 : inner;
            else if (distance(o, n) <= UNIFORM_TOLERANCE) column[i] = -1;
            else column[i] = isWhite(n) && !isWhite(o) ? outer : inner;
        }
        int last = column[eye.height - 1];
        int x = column[0] == inner || last == inner ? inner : Math.max(column[0], last);
        if (x < 0) {
            // only the white stands out (an iris close to a dark skin): the iris is next to it
            return eye.width == 1 && inner < 2 ? new Box(inner + 1, eye.y, 1, eye.height) : eye;
        }
        int from = column[0] == x ? 0 : 1, to = last == x ? eye.height - 1 : 0;
        return new Box(x, eye.y + from, 1, to - from + 1);
    }

    private static boolean isWhite(int c) {
        int min = Math.min(red(c), Math.min(green(c), blue(c))), max = Math.max(red(c), Math.max(green(c), blue(c)));
        return min >= 160 && max - min <= 24;
    }

    private static int luminance(int c) {
        return 299 * red(c) + 587 * green(c) + 114 * blue(c);
    }

    /**
     * A line across the face (e.g. a headband) rather than an eye
     */
    private static boolean continuesInwards(int[][] face, Box box) {
        int inner = box.x + box.width;
        for (int y = box.y; y < box.y + box.height; y++) {
            if (distance(face[y][inner], face[y][inner - 1]) <= SKIN_TOLERANCE) return true;
        }
        return false;
    }

    /**
     * Fangs on a small mouth from the given row down (the four wide ones on a four wide mouth), otherwise the three
     * wide ones if that row shows plain skin
     */
    private static @Nullable Overlay fangs(boolean[][] feature, boolean[][] covered, int row, boolean right) {
        for (int y = row; y < SIZE; y++) {
            // the first run of mouth pixels in the row
            int from = 1;
            while (from < SIZE - 1 && !feature[y][from]) from++;
            int to = from;
            while (to + 1 < SIZE - 1 && feature[y][to + 1]) to++;
            int width = to - from + 1;
            if (from == SIZE - 1 || width > 4 || from + to < 5 || from + to > 9) continue;
            boolean hidden = false;
            for (int x = from; x <= to; x++) hidden |= covered[y][x] || covered[y][SIZE - 1 - x];
            if (!hidden) return width == 4 ? new Overlay("fangs1", from, y) : new Overlay("fangs0", width < 3 ? from - 1 : from, y);
        }
        if (row >= SIZE) return null;
        for (int x = 2; x < SIZE - 2; x++) {
            if (feature[row][x] || covered[row][x]) return null;
        }
        return new Overlay("fangs0", right ? 3 : 2, row);
    }

    private static void collect(boolean[][] mask, boolean[][] seen, int x, int y, List<int[]> pixels) {
        if (y < 0 || y >= SIZE || x < 1 || x > 2 || seen[y][x] || !mask[y][x]) return;
        seen[y][x] = true;
        pixels.add(new int[]{x, y});
        collect(mask, seen, x + 1, y, pixels);
        collect(mask, seen, x - 1, y, pixels);
        collect(mask, seen, x, y + 1, pixels);
        collect(mask, seen, x, y - 1, pixels);
    }

    private static Box bounds(List<int[]> pixels) {
        int minX = SIZE, minY = SIZE, maxX = -1, maxY = -1;
        for (int[] p : pixels) {
            minX = Math.min(minX, p[0]);
            minY = Math.min(minY, p[1]);
            maxX = Math.max(maxX, p[0]);
            maxY = Math.max(maxY, p[1]);
        }
        return new Box(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static double distance(int a, int b) {
        int dr = red(a) - red(b), dg = green(a) - green(b), db = blue(a) - blue(b);
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    private static int red(int c) {
        return (c >> 16) & 0xFF;
    }

    private static int green(int c) {
        return (c >> 8) & 0xFF;
    }

    private static int blue(int c) {
        return c & 0xFF;
    }
}
