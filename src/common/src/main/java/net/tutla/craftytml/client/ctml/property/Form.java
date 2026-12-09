package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there are no forms.
 *
 * @ctml.on input, textarea, select
 * @ctml.example <input type="text" form="signup">
 */
public class Form extends ElementProperty {
    public Form(){
        super("form", ElementPropertyType.STRING, CTMLTokenType.FORM);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
