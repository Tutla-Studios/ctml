package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Step for arrow keys and range dragging on a number or range. Whole number, defaults to 1.
 *
 * @ctml.on input
 * @ctml.example <input type="range" min=0 max=100 step=10>
 */
public class Step extends ElementProperty {
    public Step(){
        super("step", ElementPropertyType.INTEGER, CTMLTokenType.STEP);
    }

    /** The step, at least 1. */
    public int getAmount(){
        return getValue() instanceof Integer amount ? Math.max(1, amount) : 1;
    }
}
