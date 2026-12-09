package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Radio group name: checking one radio unchecks the others with the same name on the screen.
 *
 * @ctml.on input
 * @ctml.example <input type="radio" name="colour" value="red">
 */
public class Name extends ElementProperty {
    public Name(){
        super("name", ElementPropertyType.STRING, CTMLTokenType.NAME);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
