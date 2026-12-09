package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there are no forms.
 *
 * @ctml.on input
 * @ctml.example <input type="text" formenctype="text/plain">
 */
public class FormEncType extends ElementProperty {
    public FormEncType(){
        super("formenctype", ElementPropertyType.STRING, CTMLTokenType.FORMENCTYPE);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
