package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Horizontal scroll offset; set it to scroll from a script.
 *
 * @ctml.on any element that scrolls
 * @ctml.example scrollx="40"
 */
public class ScrollX extends ElementProperty {
    public ScrollX(){
        super("scrollx", ElementPropertyType.INTEGER, CTMLTokenType.SCROLLX);
    }

    public int getPixels(){
        return getValue() instanceof Integer pixels ? Math.max(0, pixels) : 0;
    }
}
