package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Minimum for a number or range. Ranges default to 0; numbers have no minimum.
 *
 * @ctml.on input
 * @ctml.example <input type="range" min=0 max=10>
 */
public class Min extends ElementProperty {
    public Min(){
        super("min", ElementPropertyType.INTEGER, CTMLTokenType.MIN);
    }

    /** The minimum, or fallback if unset. */
    public int getLimit(int fallback){
        return getValue() instanceof Integer limit ? limit : fallback;
    }
}
