package net.tutla.craftytml.client.render;

import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.util.List;

/** Grabbing and moving draggable elements in a laid-out tree. No game dependency. */
public final class CTMLDrag {
    private CTMLDrag(){}

    /** A grabbed box and its starting position. */
    public static final class Grip {
        private final DOMTreeElement element;
        private final int startX;
        private final int startY;
        private final double grabX;
        private final double grabY;
        private final int minX;
        private final int maxX;
        private final int minY;
        private final int maxY;

        private Grip(DOMTreeElement element, int startX, int startY, double grabX, double grabY,
                     int minX, int maxX, int minY, int maxY){
            this.element = element;
            this.startX = startX;
            this.startY = startY;
            this.grabX = grabX;
            this.grabY = grabY;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
        }

        public DOMTreeElement element(){
            return element;
        }

        /**
         * Moves the element to follow the cursor, relative to the grab point, so dropped or clamped frames don't make
         * it lag.
         */
        public void follow(double mouseX, double mouseY){
            int x = Math.clamp(startX + Math.round(mouseX - grabX), minX, maxX);
            int y = Math.clamp(startY + Math.round(mouseY - grabY), minY, maxY);
            element.setDragOffset(x, y);
            // and how far along the room that was, which is what survives a resize
            element.setDragShare(
                    maxX > minX ? (x - minX) / (float) (maxX - minX) : -1,
                    maxY > minY ? (y - minY) / (float) (maxY - minY) : -1);
        }
    }

    /**
     * Detects a drag whose release was missed (released outside the window, or the screen changed). The button state
     * can't be queried, so a cursor drawn away from where the drag last saw it for several frames means the button is
     * up.
     */
    public static final class Watch {
        /** Pixels the cursor may stray from the drag before counting as away. */
        public static final int SLACK = 2;
        /** Consecutive frames away before the drag is released. */
        public static final int PATIENCE = 3;

        private double x;
        private double y;
        private int away;

        /** Records where the drag just moved to. */
        public void saw(double mouseX, double mouseY){
            x = mouseX;
            y = mouseY;
            away = 0;
        }

        /** Called each frame with the drawn cursor. Returns true when the drag should be released. */
        public boolean lost(double mouseX, double mouseY){
            if (Math.abs(mouseX - x) <= SLACK && Math.abs(mouseY - y) <= SLACK) {
                away = 0;
                return false;
            }
            return ++away >= PATIENCE;
        }
    }

    /** The draggable box under the cursor, or null. The root itself is never grabbed. */
    public static Grip grab(CTMLLayout.Box root, double mouseX, double mouseY){
        return root == null ? null : search(root, null, mouseX, mouseY);
    }

    /**
     * Searches topmost and deepest first, so the visible box and the innermost draggable win. Only clipping boxes stop
     * the search, since children can overflow their parent.
     */
    private static Grip search(CTMLLayout.Box box, CTMLLayout.Box parent, double mouseX, double mouseY){
        if (!CTMLScroll.shown(box)) return null; // not drawn, so not grabbable
        if (CTMLScroll.clipsAway(box, mouseX, mouseY)) return null;

        List<CTMLLayout.Box> children = CTMLLayout.paintOrder(box.children());
        for (int i = children.size() - 1; i >= 0; i--) {
            Grip grip = search(children.get(i), box, mouseX, mouseY);
            if (grip != null) return grip;
        }

        if (parent == null || !box.element().isDraggable()) return null;
        if (!CTMLScroll.within(mouseX, mouseY, box.x(), box.y(), box.right(), box.bottom())) return null;
        return grip(box, parent, mouseX, mouseY);
    }

    /**
     * Grabs within the parent's content box, or its scrollable area if it scrolls. Layout clamps to the same room, so
     * they always agree.
     */
    private static Grip grip(CTMLLayout.Box box, CTMLLayout.Box parent, double mouseX, double mouseY){
        DOMTreeElement element = box.element();
        int baseX = box.flowX(); // where layout would have put it, drag aside
        int baseY = box.flowY();

        int left = parent.contentX() - parent.port().scrollX();
        int top = parent.contentY() - parent.port().scrollY();
        int roomWidth = CTMLLayout.dragRoomWidth(parent, box);
        int roomHeight = CTMLLayout.dragRoomHeight(parent, box);

        int minX = left - baseX;
        int minY = top - baseY;
        return new Grip(element, element.getDragX(), element.getDragY(), mouseX, mouseY,
                minX, Math.max(minX, left + roomWidth - box.width() - baseX),
                minY, Math.max(minY, top + roomHeight - box.height() - baseY));
    }
}
