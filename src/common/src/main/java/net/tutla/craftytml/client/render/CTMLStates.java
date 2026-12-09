package net.tutla.craftytml.client.render;

import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Tracks hover, focus and active for the style variants. The screen feeds it; elements store the result.
 *
 * <p>Hover and active apply to the whole chain under the cursor, as in css. Focus applies to the element only; its
 * ancestors get focus-within.
 *
 * <p>Only changes are sent, and only elements with a matching variant class relayout.
 */
public final class CTMLStates {
    /** Hovered chain, pressed chain, and focused element plus ancestors. */
    private List<DOMTreeElement> hovered = List.of();
    private List<DOMTreeElement> pressed = List.of();
    private List<DOMTreeElement> focused = List.of();

    /**
     * Updates hover from the boxes under the cursor, outermost first (as from {@link CTMLFocus#path}). Returns whether
     * any style changed.
     */
    public boolean cursor(List<CTMLLayout.Box> under){
        List<DOMTreeElement> now = elements(under);
        boolean moved = swap(hovered, now, CTMLElement::setHovered);
        hovered = now;
        return moved;
    }

    /** Sets the pressed chain, held until release. */
    public boolean press(List<CTMLLayout.Box> under){
        List<DOMTreeElement> now = elements(under);
        boolean moved = swap(pressed, now, CTMLElement::setActive);
        pressed = now;
        return moved;
    }

    public boolean release(){
        return press(List.of());
    }

    /** Sets focus: the element gets focus, its ancestors focus-within. */
    public boolean keyboard(DOMTreeElement focus){
        List<DOMTreeElement> now = new ArrayList<>();
        for (DOMTreeElement each = focus; each != null; each = each.getParent()) now.add(each);

        boolean moved = false;
        for (DOMTreeElement each : focused) {
            if (now.contains(each)) continue;
            moved |= each.getElement().setFocused(false);
            moved |= each.getElement().setFocusWithin(false);
        }
        for (DOMTreeElement each : now) {
            moved |= each.getElement().setFocused(each == focus);
            moved |= each.getElement().setFocusWithin(each != focus);
        }

        focused = now;
        return moved;
    }

    /** Resets all states. */
    public void clear(){
        cursor(List.of());
        release();
        keyboard(null);
    }

    private static List<DOMTreeElement> elements(List<CTMLLayout.Box> boxes){
        List<DOMTreeElement> elements = new ArrayList<>(boxes.size());
        for (CTMLLayout.Box box : boxes) elements.add(box.element());
        return elements;
    }

    /** Sets the state on elements entering the chain and clears it on those leaving. Returns whether any cared. */
    private static boolean swap(List<DOMTreeElement> was, List<DOMTreeElement> now,
                                BiPredicate<CTMLElement, Boolean> set){
        boolean moved = false;
        for (DOMTreeElement each : was) if (!now.contains(each)) moved |= set.test(each.getElement(), false);
        for (DOMTreeElement each : now) if (!was.contains(each)) moved |= set.test(each.getElement(), true);
        return moved;
    }
}
