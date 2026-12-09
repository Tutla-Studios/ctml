package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there are no forms.
 *
 * @ctml.on input, textarea
 * @ctml.example <input type="text" dirname="side">
 */
public class DirName extends ElementProperty {
    public DirName(){
        super("dirname", ElementPropertyType.STRING, CTMLTokenType.DIRNAME);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
