package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there are no forms.
 *
 * @ctml.on input
 * @ctml.example <input type="text" formnovalidate>
 */
public class FormNoValidate extends ElementProperty {
    public FormNoValidate(){
        super("formnovalidate", ElementPropertyType.BOOLEAN, CTMLTokenType.FORMNOVALIDATE);
    }

    public boolean isOn(){
        return Boolean.TRUE.equals(getValue());
    }
}
