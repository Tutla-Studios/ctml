package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there is no image input.
 *
 * @ctml.on input
 * @ctml.example <input type="text" alt="a picture">
 */
public class Alt extends ElementProperty {
    public Alt(){
        super("alt", ElementPropertyType.STRING, CTMLTokenType.ALT);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
