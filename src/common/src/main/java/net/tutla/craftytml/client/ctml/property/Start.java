package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * First number of an ordered list. Defaults to 1.
 *
 * @ctml.on ol
 * @ctml.example <ol start="5"></ol>
 */
public class Start extends ElementProperty {
    public Start(){
        super("start", ElementPropertyType.INTEGER, CTMLTokenType.START);
    }

    /** The start number, or 1. */
    public int getFirst(){
        return getValue() instanceof Integer first ? first : 1;
    }
}
