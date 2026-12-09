package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Whether a checkbox or radio is checked. Updated as the user toggles it.
 *
 * @ctml.on input
 * @ctml.example <input type="checkbox" checked>
 */
public class Checked extends ElementProperty {
    public Checked(){
        super("checked", ElementPropertyType.BOOLEAN, CTMLTokenType.CHECKED);
    }

    public boolean isOn(){
        return Boolean.TRUE.equals(getValue());
    }
}
