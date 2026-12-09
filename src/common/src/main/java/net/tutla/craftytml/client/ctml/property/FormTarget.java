package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there are no forms.
 *
 * @ctml.on input
 * @ctml.example <input type="text" formtarget="_blank">
 */
public class FormTarget extends ElementProperty {
    public FormTarget(){
        super("formtarget", ElementPropertyType.STRING, CTMLTokenType.FORMTARGET);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
