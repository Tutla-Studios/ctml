package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Texture identifier of the image, e.g. "craftytml:textures/gui/a.png".
 *
 * @ctml.on img
 * @ctml.example src="minecraft:textures/item/diamond.png"
 */
public class Source extends ElementProperty {
    public Source(){
        super("src", ElementPropertyType.STRING, CTMLTokenType.SRC);
    }

    public String getSource(){
        return getValue() instanceof String source && !source.isBlank() ? source.strip() : null;
    }
}
