package net.tutla.craftytml.client.ctml.style;

import net.tutla.craftytml.client.dom.DOMTreeNode;

/**
 * Screen-wide state that variants read: the viewport size for breakpoints, and whether the ui is dark for dark:.
 *
 * <p>Layout records the size; breakpoints are re-checked on every style read, so resizes need no notification.
 *
 * <p>Breakpoints are in gui pixels. A typical window is about 640x360 at normal gui scale, so it falls around md/lg.
 */
public final class Media {
    private Media(){}

    private static int width;
    private static int height;

    /** Host-wide dark default, used where the tree doesn't set a colour scheme. */
    private static boolean dark;

    /**
     * Bumped when non-tree style inputs change, invalidating cached boxes. The viewport isn't included; layout caches
     * by it.
     */
    private static long generation;

    /** Records the viewport size; called by layout. */
    public static void measured(int width, int height){
        Media.width = width;
        Media.height = height;
    }

    public static int width(){ return width; }
    public static int height(){ return height; }

    public static boolean isDark(){ return dark; }

    /** Sets the host-wide dark default. scheme-dark on an element or ancestor overrides it. */
    public static void dark(boolean dark){
        if (Media.dark == dark) return;
        Media.dark = dark;
        generation++;
        DOMTreeNode.touch(); // every tree on screen may look different now
    }

    public static long generation(){ return generation; }
}
