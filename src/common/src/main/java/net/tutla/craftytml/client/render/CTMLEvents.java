package net.tutla.craftytml.client.render;

import net.tutla.craftytml.client.dom.CTMLCallback;
import net.tutla.craftytml.client.dom.CTMLCallback.CallbackType;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.util.List;

/**
 * Routes presses, hovers and drags to the innermost element under the cursor with a callback, or its nearest ancestor
 * that has one (like event bubbling).
 *
 * <p>The callback name is looked up in the screen's {@link DOMContext} and called with a {@link CTMLCallback}. An
 * unregistered name does nothing and doesn't consume the event.
 *
 * <p>The one callback gets every event on the element; use {@link CTMLCallback#isPress()} to filter.
 */
public final class CTMLEvents {
    private CTMLEvents(){}

    /** The element a press here would reach, or null. */
    public static DOMTreeElement at(CTMLLayout.Box root, DOMContext ctx, double x, double y){
        return at(CTMLFocus.path(root, x, y), ctx);
    }

    /** Same, from a precomputed chain of boxes under the cursor. */
    public static DOMTreeElement at(List<CTMLLayout.Box> under, DOMContext ctx){
        if (ctx == null) return null;
        for (int i = under.size() - 1; i >= 0; i--) {
            DOMTreeElement element = under.get(i).element();
            if (element.getCallback() != null) return element;
        }
        return null;
    }

    /**
     * Fires the mouse button's callback under the cursor. Returns whether it was handled. A left click on a button
     * fires INPUT instead.
     */
    public static boolean click(CTMLLayout.Box root, DOMContext ctx, int button, double x, double y){
        DOMTreeElement target = at(root, ctx, x, y);
        if (target == null) return false;

        CallbackType type = switch (button) {
            case MouseButton.LEFT -> target.firesInput() ? CallbackType.INPUT : CallbackType.LEFT_CLICK;
            case MouseButton.RIGHT -> CallbackType.RIGHT_CLICK;
            case MouseButton.MIDDLE -> CallbackType.MIDDLE_CLICK;
            default -> null;
        };
        return type != null && ctx.fire(type, target, CTMLCallback.NO_KEY);
    }

    /** Fires INPUT on the focused element. */
    public static boolean input(DOMContext ctx, DOMTreeElement focus, int keycode){
        return ctx != null && focus != null && focus.firesInput()
                && ctx.fire(CallbackType.INPUT, focus, keycode);
    }

    public static boolean hover(DOMContext ctx, DOMTreeElement element){
        return ctx != null && ctx.fire(CallbackType.HOVER, element, CTMLCallback.NO_KEY);
    }

    public static boolean drag(DOMContext ctx, DOMTreeElement element){
        return ctx != null && ctx.fire(CallbackType.DRAG, element, CTMLCallback.NO_KEY);
    }

    /** Mouse button numbers. SDL counts from 1, so left is 1. */
    public static final class MouseButton {
        public static final int LEFT = 1;
        public static final int MIDDLE = 2;
        public static final int RIGHT = 3;

        private MouseButton(){}
    }
}
