package net.tutla.craftytml.client.render;

import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.ElementStyle.Overflow;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.util.ArrayList;
import java.util.List;

/** Overflow logic: clipping, user scrolling, scrollbar geometry, and wheel/bar handling. No game dependency. */
public final class CTMLScroll {
    /** Default scrollbar thickness. */
    public static final int DEFAULT_THICKNESS = 4;
    /** Minimum thumb length. */
    public static final int MIN_THUMB = 8;
    /** Pixels per wheel notch or arrow key. */
    public static final int WHEEL_STEP = 12;
    /** Overlap kept on page up/down. */
    public static final int PAGE_OVERLAP = 12;
    /** Smooth scroll time constant, in seconds. */
    public static final float SLIDE_TAU = 0.07f;

    public static final int DEFAULT_TRACK_COLOR = 0x33000000;
    public static final int DEFAULT_THUMB_COLOR = 0x99FFFFFF;

    private CTMLScroll(){}

    // ---- what the overflow keys add up to ----

    public static Overflow overflowX(ElementStyle style){
        return beside(style.get(ElementStyle.OVERFLOW_X, Overflow.VISIBLE), style.get(ElementStyle.OVERFLOW_Y, Overflow.VISIBLE));
    }

    public static Overflow overflowY(ElementStyle style){
        return beside(style.get(ElementStyle.OVERFLOW_Y, Overflow.VISIBLE), style.get(ElementStyle.OVERFLOW_X, Overflow.VISIBLE));
    }

    /** Css overflow computation: if the other axis scrolls, visible becomes auto and clip becomes hidden. */
    private static Overflow beside(Overflow own, Overflow other){
        if (other != Overflow.SCROLL && other != Overflow.AUTO) return own;
        return switch (own) {
            case VISIBLE -> Overflow.AUTO;
            case CLIP -> Overflow.HIDDEN;
            default -> own;
        };
    }

    /** Whether the axis clips. */
    public static boolean clips(Overflow axis){
        return axis != Overflow.VISIBLE;
    }

    /** Whether the axis has a scroll offset (not clip). */
    public static boolean scrolls(Overflow axis){
        return axis == Overflow.HIDDEN || axis == Overflow.SCROLL || axis == Overflow.AUTO;
    }

    /** Whether the user can scroll it (scroll or auto; hidden is script-only). */
    public static boolean userScrolls(Overflow axis){
        return axis == Overflow.SCROLL || axis == Overflow.AUTO;
    }

    /** Whether unused wheel scroll passes to the parent. */
    public static ElementStyle.Overscroll overscrollX(ElementStyle style){
        return style.get(ElementStyle.OVERSCROLL_BEHAVIOR_X, ElementStyle.Overscroll.AUTO);
    }

    public static ElementStyle.Overscroll overscrollY(ElementStyle style){
        return style.get(ElementStyle.OVERSCROLL_BEHAVIOR_Y, ElementStyle.Overscroll.AUTO);
    }

    /**
     * Whether this scroll slides. scroll-smooth slides only requested scrolls (asked); scroll-glide also slides wheel
     * and keys.
     */
    public static boolean slides(ElementStyle style, boolean asked){
        return switch (style.get(ElementStyle.SCROLL_BEHAVIOR, ElementStyle.ScrollBehavior.AUTO)) {
            case AUTO -> false;
            case SMOOTH -> asked;
            case GLIDE -> true;
        };
    }

    /** Whether scroll anchoring is on. */
    public static boolean anchors(ElementStyle style){
        return style.get(ElementStyle.OVERFLOW_ANCHOR, ElementStyle.OverflowAnchor.AUTO)
                == ElementStyle.OverflowAnchor.AUTO;
    }

    // ---- how the bars look ----

    public static boolean barsHidden(ElementStyle style){
        return style.get(ElementStyle.SCROLLBAR_HIDDEN, false);
    }

    public static int thickness(ElementStyle style){
        return Math.max(1, style.get(ElementStyle.SCROLLBAR_WIDTH, DEFAULT_THICKNESS));
    }

    /**
     * Scrollbar room: AUTO reserves none (bars overlay), STABLE reserves the far edge whenever the axis can scroll,
     * BOTH_EDGES both edges.
     */
    public static ElementStyle.ScrollbarGutter gutter(ElementStyle style){
        if (barsHidden(style)) return ElementStyle.ScrollbarGutter.AUTO;
        return style.get(ElementStyle.SCROLLBAR_GUTTER, ElementStyle.ScrollbarGutter.AUTO);
    }

    /** Gutter width for an axis: 0, or the bar thickness if the axis can show a bar. */
    public static int gutterFor(ElementStyle style, Overflow axis){
        return gutter(style) != ElementStyle.ScrollbarGutter.AUTO && userScrolls(axis) ? thickness(style) : 0;
    }

    /** Whether the near edge also gets a gutter. */
    public static boolean bothEdges(ElementStyle style){
        return gutter(style) == ElementStyle.ScrollbarGutter.BOTH_EDGES;
    }

    public static int trackColor(ElementStyle style){
        return style.get(ElementStyle.SCROLLBAR_TRACK_COLOR, DEFAULT_TRACK_COLOR);
    }

    public static int thumbColor(ElementStyle style){
        return style.get(ElementStyle.SCROLLBAR_THUMB_COLOR, DEFAULT_THUMB_COLOR);
    }

    public static int thumbRadius(ElementStyle style){
        return Math.max(0, style.get(ElementStyle.SCROLLBAR_RADIUS, 0));
    }

    /** scroll always shows a bar, auto when there is overflow, and never with hidden bars. */
    public static boolean showsBar(ElementStyle style, Overflow axis, boolean overflowing){
        if (barsHidden(style)) return false;
        return axis == Overflow.SCROLL || (axis == Overflow.AUTO && overflowing);
    }

    public static boolean showsVerticalBar(CTMLLayout.Box box){
        return showsBar(box.style(), overflowY(box.style()), box.port().maxScrollY() > 0);
    }

    public static boolean showsHorizontalBar(CTMLLayout.Box box){
        return showsBar(box.style(), overflowX(box.style()), box.port().maxScrollX() > 0);
    }

    // ---- where the bars sit ----

    /** A scrollbar's track and thumb in screen pixels. */
    public record Bar(boolean vertical, int x, int y, int width, int height,
                      int thumbX, int thumbY, int thumbWidth, int thumbHeight) {
        public int right(){ return x + width; }
        public int bottom(){ return y + height; }

        /** Thumb travel distance. */
        public int travel(){ return vertical ? height - thumbHeight : width - thumbWidth; }

        public boolean holds(double mouseX, double mouseY){
            return mouseX >= x && mouseX < right() && mouseY >= y && mouseY < bottom();
        }

        public boolean holdsThumb(double mouseX, double mouseY){
            return mouseX >= thumbX && mouseX < thumbX + thumbWidth
                    && mouseY >= thumbY && mouseY < thumbY + thumbHeight;
        }
    }

    /** The vertical bar, on the right of the scrollport, or null. */
    public static Bar verticalBar(CTMLLayout.Box box){
        if (!showsVerticalBar(box)) return null;
        CTMLLayout.Port port = box.port();
        int thick = thickness(box.style());

        // with a gutter the bar gets the room that was kept for it, otherwise it floats over the content
        int x = port.gutterRight() > 0 ? port.right() : port.right() - thick;
        // when both bars float, the horizontal one owns the corner
        int height = port.height() - (showsHorizontalBar(box) && port.gutterBottom() == 0 ? thick : 0);
        if (height <= 0) return null;

        int thumb = thumbSize(height, port.height(), port.scrollHeight());
        int thumbY = port.y() + slide(height - thumb, port.scrollY(), port.maxScrollY());
        return new Bar(true, x, port.y(), thick, height, x, thumbY, thick, thumb);
    }

    /** The horizontal bar, along the bottom of the scrollport, or null. */
    public static Bar horizontalBar(CTMLLayout.Box box){
        if (!showsHorizontalBar(box)) return null;
        CTMLLayout.Port port = box.port();
        int thick = thickness(box.style());

        int y = port.gutterBottom() > 0 ? port.bottom() : port.bottom() - thick;
        int width = port.width() - (showsVerticalBar(box) && port.gutterRight() == 0 ? thick : 0);
        if (width <= 0) return null;

        int thumb = thumbSize(width, port.width(), port.scrollWidth());
        int thumbX = port.x() + slide(width - thumb, port.scrollX(), port.maxScrollX());
        return new Bar(false, port.x(), y, width, thick, thumbX, y, thumb, thick);
    }

    /** Thumb length, proportional to port over content. */
    private static int thumbSize(int track, int port, int content){
        if (content <= 0 || port >= content) return track;
        int size = Math.round(track * (port / (float) content));
        return Math.clamp(size, Math.min(MIN_THUMB, track), track);
    }

    private static int slide(int travel, int scroll, int maxScroll){
        if (travel <= 0 || maxScroll <= 0) return 0;
        return Math.clamp(Math.round(travel * (scroll / (float) maxScroll)), 0, travel);
    }

    // ---- moving the content ----

    /** A grabbed scrollbar, mapping cursor movement to scroll. */
    public static final class Grip {
        private final DOMTreeElement element;
        private final boolean vertical;
        private final int startScroll;
        private final double grabAt;
        private final int travel;
        private final int maxScroll;

        private Grip(DOMTreeElement element, boolean vertical, int startScroll, double grabAt, int travel, int maxScroll){
            this.element = element;
            this.vertical = vertical;
            this.startScroll = startScroll;
            this.grabAt = grabAt;
            this.travel = travel;
            this.maxScroll = maxScroll;
        }

        public DOMTreeElement element(){
            return element;
        }

        /** Scrolls to match the cursor, relative to the grab point, so late or off-track moves don't drift. */
        public void follow(double mouseX, double mouseY){
            double moved = (vertical ? mouseY : mouseX) - grabAt;
            int scroll = travel <= 0
                    ? 0
                    : Math.clamp(startScroll + Math.round(moved * maxScroll / (float) travel), 0, maxScroll);
            // a thumb under the cursor goes where the cursor is, never behind it, however smooth the box asks to be
            apply(element, vertical, scroll);
        }
    }

    /** Grabs the scrollbar under a press, or null. A track press first jumps the thumb under the cursor. */
    public static Grip grab(CTMLLayout.Box root, double mouseX, double mouseY){
        return root == null ? null : searchBars(root, mouseX, mouseY);
    }

    private static Grip searchBars(CTMLLayout.Box box, double mouseX, double mouseY){
        if (!shown(box) || clipsAway(box, mouseX, mouseY)) return null;

        // a box draws its bars over its own children, so they are what the cursor meets first
        if (box.userScrollsY()) {
            Bar bar = verticalBar(box);
            if (bar != null && bar.holds(mouseX, mouseY)) return grip(box, bar, mouseX, mouseY);
        }
        if (box.userScrollsX()) {
            Bar bar = horizontalBar(box);
            if (bar != null && bar.holds(mouseX, mouseY)) return grip(box, bar, mouseX, mouseY);
        }

        List<CTMLLayout.Box> children = CTMLLayout.paintOrder(box.children());
        for (int i = children.size() - 1; i >= 0; i--) {
            Grip grip = searchBars(children.get(i), mouseX, mouseY);
            if (grip != null) return grip;
        }
        return null;
    }

    private static Grip grip(CTMLLayout.Box box, Bar bar, double mouseX, double mouseY){
        CTMLLayout.Port port = box.port();
        double pos = bar.vertical() ? mouseY : mouseX;
        int travel = bar.travel();
        int maxScroll = bar.vertical() ? port.maxScrollY() : port.maxScrollX();
        int scroll = bar.vertical() ? port.scrollY() : port.scrollX();

        if (!bar.holdsThumb(mouseX, mouseY)) { // bring the thumb to the cursor instead of jumping once it moves
            int trackStart = bar.vertical() ? bar.y() : bar.x();
            int thumb = bar.vertical() ? bar.thumbHeight() : bar.thumbWidth();
            scroll = travel <= 0
                    ? 0
                    : Math.clamp(Math.round((pos - trackStart - thumb / 2.0f) * maxScroll / travel), 0, maxScroll);
            apply(box.element(), bar.vertical(), scroll);
        }

        return new Grip(box.element(), bar.vertical(), scroll, pos, travel, maxScroll);
    }

    /** Scrolls the innermost box under the cursor that can, passing leftover to its ancestors. */
    public static boolean wheel(CTMLLayout.Box root, double mouseX, double mouseY, double deltaX, double deltaY){
        if (root == null) return false;
        int dx = Math.round((float) deltaX * WHEEL_STEP);
        int dy = Math.round((float) -deltaY * WHEEL_STEP); // a notch away from the user brings the content down
        return (dx != 0 || dy != 0) && roll(root, mouseX, mouseY, dx, dy);
    }

    private static boolean roll(CTMLLayout.Box box, double mouseX, double mouseY, int dx, int dy){
        if (!shown(box) || clipsAway(box, mouseX, mouseY)) return false;

        List<CTMLLayout.Box> children = CTMLLayout.paintOrder(box.children());
        for (int i = children.size() - 1; i >= 0; i--) {
            if (roll(children.get(i), mouseX, mouseY, dx, dy)) return true;
        }

        if (!within(mouseX, mouseY, box.x(), box.y(), box.right(), box.bottom())) return false;

        CTMLLayout.Port port = box.port();
        int moveX = box.userScrollsX() ? dx : 0;
        int moveY = box.userScrollsY() ? dy : 0;
        boolean movesX = canMove(port.scrollX(), port.maxScrollX(), moveX);
        boolean movesY = canMove(port.scrollY(), port.maxScrollY(), moveY);

        // a plain up or down notch still scrolls a box that only goes sideways
        if (!movesX && !movesY && dy != 0 && box.userScrollsX() && canMove(port.scrollX(), port.maxScrollX(), dy)) {
            moveX = dy;
            movesX = true;
        }
        // nothing left to give, so the turn goes outwards unless the box was told to keep it
        if (!movesX && !movesY) return contains(box, dx, dy);

        nudge(box, movesX ? moveX : 0, movesY ? moveY : 0);
        return true;
    }

    /** Whether a box keeps unused wheel scroll (overscroll-behavior). Only on user-scrollable axes. */
    private static boolean contains(CTMLLayout.Box box, int dx, int dy){
        ElementStyle style = box.style();
        boolean heldX = dx != 0 && box.userScrollsX() && overscrollX(style) != ElementStyle.Overscroll.AUTO;
        boolean heldY = dy != 0 && box.userScrollsY() && overscrollY(style) != ElementStyle.Overscroll.AUTO;
        return heldX || heldY;
    }

    /** Scrolls a box's content by a clamped amount, smoothly if configured. */
    private static void nudge(CTMLLayout.Box box, int dx, int dy){
        CTMLLayout.Port port = box.port();
        scrollTo(box,
                Math.clamp(target(box, false) + dx, 0, port.maxScrollX()),
                Math.clamp(target(box, true) + dy, 0, port.maxScrollY()), false);
    }

    /** Where the content is heading, so repeated notches during a slide add up. */
    private static int target(CTMLLayout.Box box, boolean vertical){
        return vertical ? box.element().getScrollTargetY() : box.element().getScrollTargetX();
    }

    /** Scrolls a box to an offset, sliding if configured. asked marks script or ui requested scrolls. */
    public static void scrollTo(CTMLLayout.Box box, int scrollX, int scrollY, boolean asked){
        if (slides(box.style(), asked)) box.element().slideScrollTo(scrollX, scrollY);
        else box.element().setScrollOffset(scrollX, scrollY);
    }

    // ---- the keyboard ----

    /** Scroll keys, mapped from key codes by the screen. */
    public enum Nudge {
        LINE_UP, LINE_DOWN, LINE_LEFT, LINE_RIGHT, PAGE_UP, PAGE_DOWN, TO_START, TO_END;

        public boolean isVertical(){
            return this != LINE_LEFT && this != LINE_RIGHT;
        }
    }

    /**
     * Scrolls from a key, passing leftover outward like the wheel. Starts at focus, or the outermost scroll container
     * if nothing is focused.
     */
    public static boolean key(CTMLLayout.Box root, DOMTreeElement focus, Nudge nudge){
        if (root == null || nudge == null) return false;

        List<CTMLLayout.Box> path = focus == null ? null : path(root, focus);
        if (path == null || path.isEmpty()) {
            CTMLLayout.Box outer = outermost(root);
            path = outer == null ? List.of() : path(root, outer.element());
        }

        for (int i = path.size() - 1; i >= 0; i--) {
            CTMLLayout.Box box = path.get(i);
            if (press(box, nudge)) return true;
            if (contains(box, nudge.isVertical() ? 0 : 1, nudge.isVertical() ? 1 : 0)) return true;
        }
        return false;
    }

    /** Applies a key to one box. False if it can't scroll further that way. */
    private static boolean press(CTMLLayout.Box box, Nudge nudge){
        CTMLLayout.Port port = box.port();
        boolean vertical = nudge.isVertical();
        if (!(vertical ? box.userScrollsY() : box.userScrollsX())) return false;

        int max = vertical ? port.maxScrollY() : port.maxScrollX();
        if (max <= 0) return false;

        int page = Math.max(WHEEL_STEP, (vertical ? port.height() : port.width()) - PAGE_OVERLAP);
        int at = target(box, vertical);
        int want = switch (nudge) {
            case LINE_UP, LINE_LEFT -> at - WHEEL_STEP;
            case LINE_DOWN, LINE_RIGHT -> at + WHEEL_STEP;
            case PAGE_UP -> at - page;
            case PAGE_DOWN -> at + page;
            case TO_START -> 0;
            case TO_END -> max;
        };

        int scroll = Math.clamp(want, 0, max);
        if (scroll == at) return false;
        scrollTo(box, vertical ? port.scrollX() : scroll, vertical ? scroll : port.scrollY(), false);
        return true;
    }

    /** The outermost scrollable box (stands in for the page). */
    private static CTMLLayout.Box outermost(CTMLLayout.Box box){
        if (!shown(box)) return null;
        if (box.userScrollsX() || box.userScrollsY()) return box;
        for (CTMLLayout.Box child : box.children()) {
            CTMLLayout.Box found = outermost(child);
            if (found != null) return found;
        }
        return null;
    }

    /** Boxes from the root to the element's box, outermost first, or empty. */
    public static List<CTMLLayout.Box> path(CTMLLayout.Box root, DOMTreeElement element){
        List<CTMLLayout.Box> path = new ArrayList<>();
        return walkTo(root, element, path) ? path : List.of();
    }

    private static boolean walkTo(CTMLLayout.Box box, DOMTreeElement element, List<CTMLLayout.Box> path){
        path.add(box);
        if (box.element() == element) return true;
        for (CTMLLayout.Box child : box.children()) if (walkTo(child, element, path)) return true;
        path.removeLast();
        return false;
    }

    // ---- sliding, holding still and bringing into view ----

    /** Advances smooth scrolls by the frame time. Returns true if something moved, so the screen relays out. */
    public static boolean animate(CTMLLayout.Box box, float seconds){
        if (box == null || seconds <= 0) return false;
        boolean moved = box.element().advanceScroll(seconds, SLIDE_TAU);
        for (CTMLLayout.Box child : box.children()) moved |= animate(child, seconds);
        return moved;
    }

    /**
     * Scroll anchoring: each container remembers the deepest visible box and its position, and compensates the scroll
     * offset if it moves. Returns true if an offset was corrected, so the caller can relay out.
     *
     * <p>Using the deepest box also keeps resizes inside the anchor stable, and handles containers with a single child.
     */
    public static boolean anchor(CTMLLayout.Box box){
        boolean moved = false;
        if (box != null) {
            moved = hold(box);
            for (CTMLLayout.Box child : box.children()) moved |= anchor(child);
        }
        return moved;
    }

    private static boolean hold(CTMLLayout.Box box){
        DOMTreeElement element = box.element();
        CTMLLayout.Port port = box.port();
        if ((port.maxScrollX() <= 0 && port.maxScrollY() <= 0) || !anchors(box.style())) {
            element.setScrollAnchor(null, 0, 0);
            return false;
        }

        // the box picked last time, as long as it is still somewhere under this one. A scroll of its own
        // picks a new one, since what the user then looks at is somewhere else entirely
        DOMTreeElement held = element.getScrollAnchor();
        CTMLLayout.Box anchor = held == null ? null : boxFor(box, held);
        if (anchor == null) {
            CTMLLayout.Box picked = anchorBox(box, port);
            element.setScrollAnchor(picked == null ? null : picked.element(),
                    picked == null ? 0 : showsAtX(picked, port),
                    picked == null ? 0 : showsAtY(picked, port));
            return false;
        }

        // where the box shows through the scrollport, which is what must not move. At the very start of
        // an axis nothing is held: something growing above the content is meant to push it down
        int wasX = element.getScrollAnchorX();
        int wasY = element.getScrollAnchorY();
        int driftX = port.scrollX() == 0 ? 0 : showsAtX(anchor, port) - wasX;
        int driftY = port.scrollY() == 0 ? 0 : showsAtY(anchor, port) - wasY;
        if (driftX == 0 && driftY == 0) return false;

        int scrollX = Math.clamp(port.scrollX() + driftX, 0, port.maxScrollX());
        int scrollY = Math.clamp(port.scrollY() + driftY, 0, port.maxScrollY());
        if (scrollX == port.scrollX() && scrollY == port.scrollY()) return false;

        element.setScrollOffset(scrollX, scrollY); // at once: this is a correction, not a scroll
        element.setScrollAnchor(anchor.element(), wasX, wasY); // and it is still meant to show there
        return true;
    }

    /** Box offset from the scrollport's near edge, before scrolling. */
    private static int showsAtY(CTMLLayout.Box box, CTMLLayout.Port port){
        return box.flowY() - port.y();
    }

    private static int showsAtX(CTMLLayout.Box box, CTMLLayout.Port port){
        return box.flowX() - port.x();
    }

    /** The box under this one holding the element, or null. */
    private static CTMLLayout.Box boxFor(CTMLLayout.Box box, DOMTreeElement element){
        List<CTMLLayout.Box> path = path(box, element);
        return path.size() < 2 ? null : path.getLast();
    }

    /** The deepest visible box: the first child reaching into the port, recursively. */
    private static CTMLLayout.Box anchorBox(CTMLLayout.Box box, CTMLLayout.Port port){
        CTMLLayout.Box picked = anchorChild(box, port);
        while (picked != null) {
            CTMLLayout.Box deeper = anchorChild(picked, port);
            if (deeper == null) return picked;
            picked = deeper;
        }
        return null;
    }

    /** The first child reaching into the scrollport. */
    private static CTMLLayout.Box anchorChild(CTMLLayout.Box box, CTMLLayout.Port port){
        for (CTMLLayout.Box child : box.children()) {
            if (child.isFixed() || child.offsetX() != 0 || child.offsetY() != 0) continue; // out of the flow
            if (child.bottom() > port.y() && child.right() > port.x()) return child;
        }
        return null;
    }

    /**
     * Scrolls every ancestor container just enough to show the element (scrollIntoView), innermost first, accounting
     * for scrolls already computed so nested cases finish in one pass.
     *
     * <p>Each outer container only needs to show the part visible through the inner one.
     */
    public static boolean intoView(CTMLLayout.Box root, DOMTreeElement element){
        List<CTMLLayout.Box> path = path(root, element);
        if (path.size() < 2) return false;

        CTMLLayout.Box target = path.getLast();
        int left = target.x();
        int top = target.y();
        int right = target.right();
        int bottom = target.bottom();

        boolean moved = false;
        for (int i = path.size() - 2; i >= 0; i--) {
            CTMLLayout.Box box = path.get(i);
            CTMLLayout.Port port = box.port();
            if (port.maxScrollX() > 0 || port.maxScrollY() > 0) {
                int dx = reveal(left, right, port.x(), port.right());
                int dy = reveal(top, bottom, port.y(), port.bottom());

                int scrollX = Math.clamp(port.scrollX() + dx, 0, port.maxScrollX());
                int scrollY = Math.clamp(port.scrollY() + dy, 0, port.maxScrollY());
                if (scrollX != port.scrollX() || scrollY != port.scrollY()) {
                    scrollTo(box, scrollX, scrollY, true);
                    moved = true;

                    // the content moves by however far it really went, and the element with it
                    int wentX = scrollX - port.scrollX();
                    int wentY = scrollY - port.scrollY();
                    left -= wentX;
                    right -= wentX;
                    top -= wentY;
                    bottom -= wentY;
                }
            }

            // and only as much of it as this box can show is left for the box around it to bring in
            if (box.clipsX()) {
                left = Math.max(left, port.x());
                right = Math.min(right, port.right());
            }
            if (box.clipsY()) {
                top = Math.max(top, port.y());
                bottom = Math.min(bottom, port.bottom());
            }
            if (right <= left || bottom <= top) break; // nothing of it is on show at all
        }
        return moved;
    }

    /** Handles scrollinto requests anywhere in the tree, consuming each so it runs once. */
    public static boolean intoViewPending(CTMLLayout.Box root){
        return root != null && pending(root, root);
    }

    private static boolean pending(CTMLLayout.Box root, CTMLLayout.Box box){
        boolean moved = false;

        String id = box.element().takeScrollInto();
        if (id != null && !id.isEmpty()) {
            List<DOMTreeElement> found = box.element().findByProperty("id", id);
            if (!found.isEmpty()) moved = intoView(root, found.getFirst());
        }

        for (CTMLLayout.Box child : box.children()) moved |= pending(root, child);
        return moved;
    }

    /** Minimal scroll along one axis to bring a span into the port; 0 if already visible. */
    private static int reveal(int start, int end, int portStart, int portEnd){
        if (start >= portStart && end <= portEnd) return 0;
        if (end - start > portEnd - portStart) return start - portStart; // too big to fit: line up the near edge
        return start < portStart ? start - portStart : end - portEnd;
    }

    private static boolean canMove(int scroll, int maxScroll, int delta){
        if (delta == 0) return false;
        return delta < 0 ? scroll > 0 : scroll < maxScroll;
    }

    private static void apply(DOMTreeElement element, boolean vertical, int scroll){
        element.setScrollOffset(
                vertical ? element.getScrollX() : scroll,
                vertical ? scroll : element.getScrollY());
    }

    // ---- shared with hit testing ----

    /** Whether the box is drawn (invisible boxes ignore the cursor). */
    static boolean shown(CTMLLayout.Box box){
        ElementStyle style = box.style();
        return style.get(ElementStyle.VISIBILITY) != ElementStyle.Visibility.HIDDEN
                && style.get(ElementStyle.OPACITY, 1.0f) > 0.0f;
    }

    /** Whether the cursor is in a region this box clips away. Gutters count as inside, so bars stay grabbable. */
    static boolean clipsAway(CTMLLayout.Box box, double mouseX, double mouseY){
        CTMLLayout.Port port = box.port();
        if (box.clipsX() && (mouseX < port.x() || mouseX >= port.right() + port.gutterRight())) return true;
        return box.clipsY() && (mouseY < port.y() || mouseY >= port.bottom() + port.gutterBottom());
    }

    static boolean within(double x, double y, int left, int top, int right, int bottom){
        return x >= left && x < right && y >= top && y < bottom;
    }
}
