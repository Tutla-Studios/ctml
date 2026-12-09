package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Min characters for the field to be valid. Doesn't block typing; reported by isValid.
 *
 * @ctml.on input, textarea
 * @ctml.example <input type="text" minlength=3>
 */
public class MinLength extends ElementProperty {
    public MinLength(){
        super("minlength", ElementPropertyType.INTEGER, CTMLTokenType.MINLENGTH);
    }

    public int getLimit(){
        return getValue() instanceof Integer limit ? Math.max(0, limit) : 0;
    }
}
