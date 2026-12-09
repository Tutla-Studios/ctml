package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Name of a function in the dom context. It receives every event on the element, not only presses, so check the
 * callback's type.
 *
 * @ctml.on any element
 * @ctml.example callback="clickCookie"
 */
public class Callback extends ElementProperty {
    public Callback(){
        super("callback", ElementPropertyType.STRING, CTMLTokenType.CALLBACK);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
