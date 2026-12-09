package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: a textarea never wraps; it scrolls sideways.
 *
 * @ctml.on textarea
 * @ctml.example <textarea wrap="soft"></textarea>
 */
public class Wrap extends ElementProperty {
    public Wrap(){
        super("wrap", ElementPropertyType.STRING, CTMLTokenType.WRAP);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
