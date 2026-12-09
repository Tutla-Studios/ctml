package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * The element's id, used by getElementById. Elements without one get a generated id when needed.
 *
 * @ctml.on any element
 * @ctml.example id="cookie-counter"
 */
public class ID extends ElementProperty {
    public ID(){
        super("id", ElementPropertyType.STRING, CTMLTokenType.ID);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
