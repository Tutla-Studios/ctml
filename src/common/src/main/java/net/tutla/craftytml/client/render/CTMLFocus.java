package net.tutla.craftytml.client.render;

import net.tutla.craftytml.client.ctml.property.TabIndex;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Keyboard focus and the focus ring.
 *
 * <p>Elements are focusable with a tabindex; scroll containers always are. tabindex works as in html: 0 is markup
 * order, positive goes first in ascending order, negative is click-focusable only.
 *
 * <p>A press focuses the element under it or its nearest focusable ancestor. The wheel doesn't change focus.
 */
public final class CTMLFocus {
    private CTMLFocus(){}

    /** Whether the box can take focus. */
    public static boolean focusable(CTMLLayout.Box box){
        if (!CTMLScroll.shown(box)) return false;
        int index = box.element().getTabIndex();
        return index != TabIndex.UNSET || box.userScrollsX() || box.userScrollsY();
    }

    /** Whether tab stops on it (not with a negative tabindex). */
    public static boolean tabbable(CTMLLayout.Box box){
        if (!focusable(box)) return false;
        int index = box.element().getTabIndex();
        // unset and focusable means it scrolls, and a box that scrolls is somewhere tab should stop
        return index >= 0 || index == TabIndex.UNSET;
    }

    /** Tab order: positive tabindex ascending, then the rest in markup order. Ties keep markup order. */
    public static List<CTMLLayout.Box> order(CTMLLayout.Box root){
        List<CTMLLayout.Box> found = new ArrayList<>();
        gather(root, found);

        List<CTMLLayout.Box> sorted = new ArrayList<>(found);
        sorted.sort(Comparator.comparingInt(box -> {
            int index = box.element().getTabIndex();
            return index > 0 ? index : Integer.MAX_VALUE; // the numbered ones first, the rest as written
        }));
        return sorted;
    }

    private static void gather(CTMLLayout.Box box, List<CTMLLayout.Box> found){
        if (!CTMLScroll.shown(box)) return;
        if (tabbable(box)) found.add(box);
        for (CTMLLayout.Box child : box.children()) gather(child, found);
    }

    /**
     * The next tab target, wrapping at the ends, or null. With no focus, starts at the first (or last, going
     * backwards).
     */
    public static DOMTreeElement next(CTMLLayout.Box root, DOMTreeElement from, boolean backwards){
        if (root == null) return null;
        List<CTMLLayout.Box> order = order(root);
        if (order.isEmpty()) return null;

        int at = -1;
        for (int i = 0; i < order.size(); i++) {
            if (order.get(i).element() == from) {
                at = i;
                break;
            }
        }

        if (at < 0) return (backwards ? order.getLast() : order.getFirst()).element();
        int step = backwards ? -1 : 1;
        return order.get(Math.floorMod(at + step, order.size())).element();
    }

    /**
     * What a press here focuses: the innermost focusable box under the cursor or its nearest focusable ancestor. Null
     * leaves focus unchanged.
     */
    public static DOMTreeElement at(CTMLLayout.Box root, double x, double y){
        List<CTMLLayout.Box> under = path(root, x, y);

        for (int i = under.size() - 1; i >= 0; i--) {
            if (focusable(under.get(i))) return under.get(i).element();
        }
        return null;
    }

    /** Boxes under the cursor, outermost first. Empty if none. */
    public static List<CTMLLayout.Box> path(CTMLLayout.Box root, double x, double y){
        List<CTMLLayout.Box> under = new ArrayList<>();
        if (root == null || !hit(root, x, y, under)) return List.of();
        return under;
    }

    /** Collects boxes from the root to the innermost hit, outermost first. The topmost child wins. */
    private static boolean hit(CTMLLayout.Box box, double x, double y, List<CTMLLayout.Box> path){
        if (!CTMLScroll.shown(box) || CTMLScroll.clipsAway(box, x, y)) return false;

        List<CTMLLayout.Box> children = CTMLLayout.paintOrder(box.children());
        for (int i = children.size() - 1; i >= 0; i--) {
            if (hit(children.get(i), x, y, path)) {
                path.addFirst(box);
                return true;
            }
        }

        if (!CTMLScroll.within(x, y, box.x(), box.y(), box.right(), box.bottom())) return false;
        path.add(box);
        return true;
    }
}
