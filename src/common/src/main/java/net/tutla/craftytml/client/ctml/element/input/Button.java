package net.tutla.craftytml.client.ctml.element.input;

import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.CTMLElementProperties;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Something to press. A click, or enter/space while focused, calls the function named by callback with a {@link
 * net.tutla.craftytml.client.dom.CTMLCallback} of type INPUT.
 *
 * <p>That function hears every event on the button, not only presses (hover included), so check the callback's type.
 *
 * <p>Inline-block, centred text, and always in the tab order.
 *
 * @ctml.group input
 * @ctml.properties callback, tabindex
 * @ctml.example <button class="px-2 py-1 bg-sky-600 rounded hover:bg-sky-500" callback="sayHi" text="press me"></button>
 */
public class Button extends CTMLElement {
    private static final ElementStyle BUTTON_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE_BLOCK)
            .set(ElementStyle.TEXT_ALIGN, ElementStyle.TextAlign.CENTER)
            .build();

    public Button(){
        super("button", CTMLElementProperties.newElementProperties(), true,
                CTMLTokenType.BUTTON, CTMLTokenType.BUTTON_CLOSING);
    }

    @Override
    public ElementStyle defaultStyle(){
        return BUTTON_DEFAULTS;
    }

    /** Tabbable in markup order. */
    @Override
    public int defaultTabIndex(){
        return 0;
    }

    @Override
    public boolean firesInput(){
        return true;
    }
}
