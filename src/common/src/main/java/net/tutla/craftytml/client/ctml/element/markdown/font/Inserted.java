package net.tutla.craftytml.client.ctml.element.markdown.font;

import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.CTMLElementProperties;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Underlined text, for inserted content.
 *
 * @ctml.group text
 * @ctml.properties none
 * @ctml.example <ins text="put in"></ins>
 */
public class Inserted extends CTMLElement {
    private static final ElementStyle OWN_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE)
            .set(ElementStyle.UNDERLINE, true)
            .build();

    public Inserted(){
        super("ins", CTMLElementProperties.newElementProperties(), true, CTMLTokenType.INS, CTMLTokenType.INS_CLOSING);
    }

    @Override
    public ElementStyle defaultStyle(){
        return OWN_DEFAULTS;
    }
}
