package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Field can be focused and selected but not edited.
 *
 * @ctml.on input, textarea
 * @ctml.example <input type="text" value="fixed" readonly>
 */
public class ReadOnly extends ElementProperty {
    public ReadOnly(){
        super("readonly", ElementPropertyType.BOOLEAN, CTMLTokenType.READONLY);
    }

    public boolean isOn(){
        return Boolean.TRUE.equals(getValue());
    }
}
