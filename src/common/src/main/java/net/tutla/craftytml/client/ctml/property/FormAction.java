package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there are no forms.
 *
 * @ctml.on input
 * @ctml.example <input type="text" formaction="/send">
 */
public class FormAction extends ElementProperty {
    public FormAction(){
        super("formaction", ElementPropertyType.STRING, CTMLTokenType.FORMACTION);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
