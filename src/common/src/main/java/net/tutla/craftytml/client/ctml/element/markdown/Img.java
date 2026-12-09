package net.tutla.craftytml.client.ctml.element.markdown;

import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.CTMLElementProperties;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.property.Source;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * An image. src names the texture; the element takes the texture's size unless width or height is set, and setting only
 * one keeps the aspect ratio. object-fit controls how it fills a different-shaped box.
 *
 * <p>Holds no children but still needs a closing tag.
 *
 * @ctml.group media
 * @ctml.properties src
 * @ctml.example <img src="minecraft:textures/block/stone.png" class="w-5 h-5 rounded-sm"></img>
 */
public class Img extends CTMLElement {
    /** Inline, as in html. */
    private static final ElementStyle IMG_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE_BLOCK)
            .set(ElementStyle.OBJECT_FIT, ElementStyle.ObjectFit.FILL) // css's own initial value
            .build();

    public Img(){
        super("img", CTMLElementProperties.newElementProperties(), false, CTMLTokenType.IMG, CTMLTokenType.IMG_CLOSING);
    }

    @Override
    public ElementStyle defaultStyle(){
        return IMG_DEFAULTS;
    }

    /** The src texture, or null. */
    public String source(){
        return resolve(propertyList.propertyFromName("src") instanceof Source src ? src.getSource() : null);
    }
}
