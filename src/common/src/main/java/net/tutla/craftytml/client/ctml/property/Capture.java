package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there is no file input.
 *
 * @ctml.on input
 * @ctml.example <input type="text" capture="user">
 */
public class Capture extends ElementProperty {
    public Capture(){
        super("capture", ElementPropertyType.STRING, CTMLTokenType.CAPTURE);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
