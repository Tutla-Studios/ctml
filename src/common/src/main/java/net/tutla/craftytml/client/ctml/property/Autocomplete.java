package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there is no autofill.
 *
 * @ctml.on input, textarea, select
 * @ctml.example <input type="text" autocomplete="off">
 */
public class Autocomplete extends ElementProperty {
    public Autocomplete(){
        super("autocomplete", ElementPropertyType.STRING, CTMLTokenType.AUTOCOMPLETE);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
