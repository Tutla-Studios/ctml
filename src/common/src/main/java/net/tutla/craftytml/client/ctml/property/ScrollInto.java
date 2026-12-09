package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Id of a descendant to scroll into view. Consumed by layout, which clears it after scrolling.
 *
 * @ctml.on any element that scrolls
 * @ctml.example scrollinto="last-row"
 */
public class ScrollInto extends ElementProperty {
    public ScrollInto(){
        super("scrollinto", ElementPropertyType.STRING, CTMLTokenType.SCROLLINTO);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
