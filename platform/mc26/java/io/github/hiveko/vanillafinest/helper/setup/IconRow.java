package io.github.hiveko.vanillafinest.helper.setup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.gui.components.AbstractWidget;

/**
 * Lays out the row of square icon buttons on the title and pause screens to fit the menu's buttons.
 *
 * <p>The menu's shape comes from the nearest row of two half-width buttons (title screen: Options and Quit
 * Game; pause screen: Options and World Options, or Advancements and Statistics).
 *
 * <ul>
 * <li>Exactly {@value #FULL_ROW} icons: the row is stretched between the menu's left and right edges. The
 * left four span the left half-width button and the right four the right one, so the gap in the middle of
 * the row is the gap between those two buttons.</li>
 * <li>Any other number: the row is centred, and every gap is the gap between the two half-width buttons
 * (4 pixels on the title screen, 8 on the pause screen). An even number of icons then lines up with the
 * inner edges of the half-width buttons; with an odd number one icon stands in the middle.</li>
 * </ul>
 */
final class IconRow {
    private static final int ICON = 20;
    /** The number of icons that is stretched over the whole width of the menu. */
    private static final int FULL_ROW = 8;
    private static final int MIN_GAP = 2;
    /** Two buttons count as a pair of half-width buttons when they are this close together. */
    private static final int PAIR_GAP = 12;

    private IconRow() {}

    /**
     * Lays the icons out; {@code row} are the icon buttons of the row from left to right, {@code widgets}
     * everything on the screen. The order of {@code row} is kept whatever the icons' positions are now, so
     * another mod moving some of them between two calls cannot change it. Does nothing when no pair of
     * half-width buttons is found.
     */
    static void stretch(List<AbstractWidget> widgets, List<AbstractWidget> row) {
        List<AbstractWidget> icons = new ArrayList<>();
        for (AbstractWidget w : row) if (Compat.visible(w) && widgets.contains(w)) icons.add(w);
        if (icons.size() < 2) return;
        int rowY = icons.get(0).getY();

        AbstractWidget[] pair = halfButtons(widgets, rowY);
        if (pair == null) return;
        int left = pair[0].getX(), leftEnd = pair[0].getRight();
        int rightStart = pair[1].getX(), right = pair[1].getRight();

        int n = icons.size();
        int[] xs = null;
        if (n == FULL_ROW) {
            int[] a = spread(n / 2, left, leftEnd);
            int[] b = spread(n / 2, rightStart, right);
            if (a != null && b != null) xs = join(a, b);
        }
        if (xs == null) xs = centred(n, leftEnd, rightStart);
        for (int i = 0; i < n; i++) {
            if (icons.get(i).getX() != xs[i]) icons.get(i).setX(xs[i]);
        }
    }

    /**
     * The x of {@code count} icons spread from {@code from} to {@code to} with equal gaps (pixels that do not
     * divide go to the middle gaps), or null when they would be closer than {@value #MIN_GAP} pixels.
     */
    private static int[] spread(int count, int from, int to) {
        int spare = to - from - count * ICON;
        int gaps = count - 1;
        if (gaps < 1 || spare < gaps * MIN_GAP) return null;
        int gap = spare / gaps;
        int rest = spare - gap * gaps;
        int[] extra = new int[gaps];
        if (gaps % 2 == 1) {
            extra[gaps / 2] = rest;
        } else {
            extra[gaps / 2 - 1] = rest / 2;
            extra[gaps / 2] = rest - rest / 2;
        }
        int[] xs = new int[count];
        int x = from;
        for (int i = 0; i < count; i++) {
            xs[i] = x;
            if (i < gaps) x += ICON + gap + extra[i];
        }
        return xs;
    }

    /**
     * A centred row whose gaps are all the gap between the two half-width buttons ({@code leftEnd} to
     * {@code rightStart}), around the middle of that gap.
     */
    private static int[] centred(int count, int leftEnd, int rightStart) {
        int gap = Math.max(MIN_GAP, rightStart - leftEnd);
        int width = count * ICON + (count - 1) * gap;
        int[] xs = new int[count];
        int x = leftEnd + (rightStart - leftEnd - width) / 2;
        for (int i = 0; i < count; i++) {
            xs[i] = x;
            x += ICON + gap;
        }
        return xs;
    }

    private static int[] join(int[] a, int[] b) {
        int[] all = new int[a.length + b.length];
        System.arraycopy(a, 0, all, 0, a.length);
        System.arraycopy(b, 0, all, a.length, b.length);
        return all;
    }

    /**
     * The two half-width buttons standing side by side nearest to the icon row (the row below wins a tie):
     * two neighbours of the same width, wider than an icon, at most {@value #PAIR_GAP} pixels apart.
     */
    private static AbstractWidget[] halfButtons(List<AbstractWidget> widgets, int rowY) {
        List<AbstractWidget> buttons = new ArrayList<>();
        for (AbstractWidget w : widgets) {
            if (Compat.visible(w) && w.getHeight() == ICON && w.getWidth() > 2 * ICON && w.getY() != rowY) buttons.add(w);
        }
        buttons.sort(Comparator.comparingInt(AbstractWidget::getY).thenComparingInt(AbstractWidget::getX));
        AbstractWidget[] best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i + 1 < buttons.size(); i++) {
            AbstractWidget a = buttons.get(i), b = buttons.get(i + 1);
            if (a.getY() != b.getY() || a.getWidth() != b.getWidth()) continue;
            int gap = b.getX() - a.getRight();
            if (gap < 0 || gap > PAIR_GAP) continue;
            int distance = Math.abs(a.getY() - rowY) * 2 + (a.getY() < rowY ? 1 : 0);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = new AbstractWidget[] {a, b};
            }
        }
        return best;
    }
}
