package net.tutla.craftytml.client.ctml.element.markdown.paragraph;

import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.CTMLElementProperties;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Inline code. Keeps its spacing; there is no monospace font, so style it with classes.
 *
 * @ctml.group text
 * @ctml.properties none
 * @ctml.example <code class="bg-slate-800 px-1" text="w-full"></code>
 */
public class Code extends CTMLElement {
    private static final ElementStyle OWN_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE)
            .set(ElementStyle.WHITE_SPACE, ElementStyle.WhiteSpace.PRE)
            .build();

    public Code(){
        super("code", CTMLElementProperties.newElementProperties(), true, CTMLTokenType.CODE, CTMLTokenType.CODE_CLOSING);
    }

    @Override
    public ElementStyle defaultStyle(){
        return OWN_DEFAULTS;
    }
}
