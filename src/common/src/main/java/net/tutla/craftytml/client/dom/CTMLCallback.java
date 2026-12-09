package net.tutla.craftytml.client.dom;

/**
 * Passed to a callback: the element, the event type, and the context.
 *
 * <p>One callback receives every event on its element: the three mouse buttons, INPUT (a button press, or enter/space
 * while focused), HOVER on entry, and DRAG while dragging. Use {@link #isPress} if you only want presses.
 *
 * <p>Inputs, textareas and selects send INPUT on every change (each keystroke, toggle, choice, step or slider drag);
 * read the new state from the value or checked property. The keycode is the key or typed character.
 *
 * <p>Not reported: releases, wheel, other keys, scrolling, and hover exit.
 */
public class CTMLCallback {
    public enum CallbackType {
        LEFT_CLICK,
        RIGHT_CLICK,
        MIDDLE_CLICK,

        HOVER,

        INPUT, // buttons being pressed, and form controls changing
        DRAG
    }

    /** Keycode for mouse events. */
    public static final int NO_KEY = 0;

    private final CallbackType callbackType;
    private final DOMTreeElement element;
    private final int keycode; // for inputs & buttons: what was pressed, or NO_KEY for the mouse
    public final DOMContext ctx;

    public CTMLCallback(CallbackType callbackType, DOMTreeElement element, DOMContext ctx){
        this(callbackType, element, ctx, NO_KEY);
    }

    public CTMLCallback(CallbackType callbackType, DOMTreeElement element, DOMContext ctx, int keycode){
        this.callbackType = callbackType;
        this.element = element;
        this.ctx = ctx;
        this.keycode = keycode;
    }

    public CallbackType getCallbackType(){
        return callbackType;
    }

    public DOMTreeElement getElement() {
        return element;
    }

    public DOMContext getCtx(){
        return ctx;
    }

    /** The triggering key, or NO_KEY for mouse events. */
    public int getKeycode(){
        return keycode;
    }

    /**
     * Whether this is a press: an INPUT on a button, or a left click on anything else. Use it to ignore hover and other
     * events.
     */
    public boolean isPress(){
        return callbackType == CallbackType.INPUT || callbackType == CallbackType.LEFT_CLICK;
    }
}
