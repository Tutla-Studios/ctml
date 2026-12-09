package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there is no file input.
 *
 * @ctml.on input
 * @ctml.example <input type="text" accept=".png">
 */
public class Accept extends ElementProperty {
    public Accept(){
        super("accept", ElementPropertyType.STRING, CTMLTokenType.ACCEPT);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
