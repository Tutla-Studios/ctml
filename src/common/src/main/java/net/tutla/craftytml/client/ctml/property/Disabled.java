package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Disables the element: unfocusable, uneditable, unpressable and dimmed. A disabled option can't be chosen.
 *
 * @ctml.on input, textarea, select, option
 * @ctml.example <input type="text" disabled>
 */
public class Disabled extends ElementProperty {
    public Disabled(){
        super("disabled", ElementPropertyType.BOOLEAN, CTMLTokenType.DISABLED);
    }

    public boolean isOn(){
        return Boolean.TRUE.equals(getValue());
    }
}
