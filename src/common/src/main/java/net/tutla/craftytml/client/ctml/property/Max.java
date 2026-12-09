package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Maximum for a number or range. Ranges default to 100; numbers have no maximum.
 *
 * @ctml.on input
 * @ctml.example <input type="range" min=0 max=10>
 */
public class Max extends ElementProperty {
    public Max(){
        super("max", ElementPropertyType.INTEGER, CTMLTokenType.MAX);
    }

    /** The maximum, or fallback if unset. */
    public int getLimit(int fallback){
        return getValue() instanceof Integer limit ? limit : fallback;
    }
}
