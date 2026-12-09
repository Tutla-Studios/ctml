package net.tutla.craftytml.client.ctml.element;

import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.CTMLElementProperties;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.style.Length;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * The tree root, html and body in one. Fills the screen.
 *
 * @ctml.group root
 * @ctml.properties none
 * @ctml.example <ctml class="w-full h-full bg-slate-900 text-slate-100"></ctml>
 */
public class CTML extends CTMLElement {
    /**
     * Fills the screen. Inherited initial values come from {@link CTMLElement#INHERITED_INITIAL}, seeded by layout, so
     * a tree without a ctml root has them too.
     */
    private static final ElementStyle ROOT_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.WIDTH, Length.FULL)
            .set(ElementStyle.HEIGHT, Length.FULL)
            .set(ElementStyle.MARGIN, Length.ZERO)
            .set(ElementStyle.PADDING, Length.ZERO)
            .setAll(INHERITED_INITIAL)
            .build();

    public CTML(){
        super("ctml", CTMLElementProperties.newElementProperties(), true, CTMLTokenType.CTML, CTMLTokenType.CTML_CLOSING);
    }

    @Override
    public ElementStyle defaultStyle(){
        return ROOT_DEFAULTS;
    }
}
