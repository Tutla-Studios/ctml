package net.tutla.craftytml.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.dom.DOMTreeNode;

/**
 * Draws the same tree a {@link CTMLScreen} would, but over the game as a hud. Elements, styles and scripts are
 * identical; the host chooses which to build.
 *
 * <p>A hud gets no mouse or keyboard input, so:
 * <ul>
 * <li>callbacks never fire;
 * <li>hover:, focus:, focus-visible:, focus-within: and active: never hold;
 * <li>nothing drags, and scrollbars can't be grabbed.
 * </ul>
 * Script-driven features still work: ${variables}, class changes, and scroll-x, scroll-y and scroll-into (animated).
 *
 * <p>A {@link DOMContext} is still needed for variables; {@link DOMContext#fire} is just never called.
 */
public class CTMLHud implements HudElement {
    private final DOMTreeElement domTreeHeadElement;
    private final DOMContext domCtx;

    /** Last frame's boxes. */
    private CTMLLayout.Box layout;

    /** Revision and window size of that layout, to skip unchanged frames. */
    private long revision = -1;
    private int laidOutWidth = -1;
    private int laidOutHeight = -1;

    /** Last frame time, for time-based smooth scrolling. */
    private long drawnAt;

    public CTMLHud(DOMTreeElement domTreeHeadElement, DOMContext domCtx){
        this.domTreeHeadElement = domTreeHeadElement;
        this.domCtx = domCtx;
    }

    public DOMTreeElement getDomTreeHeadElement(){
        return domTreeHeadElement;
    }

    public DOMContext getDomCtx(){
        return domCtx;
    }

    /**
     * Relays out only when the dom revision or window size changes; otherwise redraws the cached boxes.
     *
     * <p>The window size is the full gui, read from the graphics.
     */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker){
        if (domTreeHeadElement == null) return;

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        // anything part way through a smooth scroll moves on by however long the last frame took,
        // which marks the tree as changed and so brings it back through the layout below
        long now = System.nanoTime();
        float elapsed = drawnAt == 0 ? 0 : Math.min(0.25f, (now - drawnAt) / 1_000_000_000.0f);
        drawnAt = now;
        CTMLScroll.animate(layout, elapsed);

        long current = DOMTreeNode.revision();
        if (layout == null || current != revision || width != laidOutWidth || height != laidOutHeight) {
            layout = CTMLRenderer.layout(domTreeHeadElement, width, height);

            // what a script asked to be brought into view, and holding still whatever a resize above
            // it would otherwise have pushed out from under the user's eye. Both move a scroll offset,
            // so the tree is laid out once more and this frame draws where things end up
            if (CTMLScroll.intoViewPending(layout) | CTMLScroll.anchor(layout)) {
                layout = CTMLRenderer.layout(domTreeHeadElement, width, height);
            }

            laidOutWidth = width;
            laidOutHeight = height;
            // laying out clamps the scroll offsets it finds, which bumps the revision itself
            revision = DOMTreeNode.revision();
        }

        // no focus: there is nothing a hud can hand the keyboard to, so no ring is ever drawn
        CTMLRenderer.paint(layout, graphics);
    }
}
