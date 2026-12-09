package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there is no on-screen keyboard.
 *
 * @ctml.on input, textarea
 * @ctml.example <input type="text" inputmode="numeric">
 */
public class InputMode extends ElementProperty {
    public InputMode(){
        super("inputmode", ElementPropertyType.STRING, CTMLTokenType.INPUTMODE);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
