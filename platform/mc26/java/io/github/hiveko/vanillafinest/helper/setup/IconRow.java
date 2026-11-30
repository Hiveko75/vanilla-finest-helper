package io.github.hiveko.vanillafinest.helper.setup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.gui.components.AbstractWidget;

/**
 * Stretches the row of square icon buttons on the title and pause screens between the left and right edges
 * of the menu's buttons, instead of leaving it centred with Minecraft's 4-pixel gaps.
 *
 * <p>The edges come from the nearest row of two half-width buttons (title screen: Options and Quit Game;
 * pause screen: Options and World Options, or Advancements and Statistics).
 *
 * <ul>
 * <li>An even number of icons: the left half of the icons spans the left half-width button and the right
 * half the right one, so the gap in the middle of the row is the gap between those two buttons.</li>
 * <li>An odd number: the icons span the whole width.</li>
 * <li>Where the space does not divide evenly, all gaps are equal except the one in the middle (an odd
 * number of gaps) or the two around the middle (an even number), which take what is left over.</li>
 * <li>Icons are never pushed closer than {@value #MIN_GAP} pixels. When they do not fit between the edges
 * like that, the row is laid out as Minecraft does: {@value #NORMAL_GAP}-pixel gaps, centred, sticking out
 * on both sides.</li>
 * </ul>
 */
final class IconRow {
    private static final int ICON = 20;
    private static final int NORMAL_GAP = 4;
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
        for (AbstractWidget w : row) if (w.visible && widgets.contains(w)) icons.add(w);
        if (icons.size() < 2) return;
        int rowY = icons.get(0).getY();

        AbstractWidget[] pair = halfButtons(widgets, rowY);
        if (pair == null) return;
        int left = pair[0].getX(), leftEnd = pair[0].getRight();
        int rightStart = pair[1].getX(), right = pair[1].getRight();

        int n = icons.size();
        int[] xs;
        if (n % 2 == 0) {
            int[] a = spread(n / 2, left, leftEnd, false);
            int[] b = spread(n / 2, rightStart, right, true);
            xs = a == null || b == null ? null : join(a, b);
        } else {
            xs = spread(n, left, right, false);
        }
        if (xs == null) xs = centred(n, (left + right) / 2);
        for (int i = 0; i < n; i++) {
            if (icons.get(i).getX() != xs[i]) icons.get(i).setX(xs[i]);
        }
    }

    /**
     * The x of {@code count} icons spread from {@code from} to {@code to}, or null when they would be closer
     * than {@value #MIN_GAP} pixels. A single icon stands at the outer edge ({@code atEnd}: the right one).
     */
    private static int[] spread(int count, int from, int to, boolean atEnd) {
        int width = to - from;
        if (count == 1) return width < ICON ? null : new int[] {atEnd ? to - ICON : from};
        int spare = width - count * ICON;
        int gaps = count - 1;
        if (spare < gaps * MIN_GAP) return null;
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

    /** Minecraft's own layout: 4-pixel gaps, centred on {@code centre}. */
    private static int[] centred(int count, int centre) {
        int width = count * ICON + (count - 1) * NORMAL_GAP;
        int[] xs = new int[count];
        int x = centre - width / 2;
        for (int i = 0; i < count; i++) {
            xs[i] = x;
            x += ICON + NORMAL_GAP;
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
            if (w.visible && w.getHeight() == ICON && w.getWidth() > 2 * ICON && w.getY() != rowY) buttons.add(w);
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
