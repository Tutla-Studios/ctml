package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Makes an ordered list count down.
 *
 * @ctml.on ol
 * @ctml.example <ol start="3" reversed></ol>
 */
public class Reversed extends ElementProperty {
    public Reversed(){
        super("reversed", ElementPropertyType.BOOLEAN, CTMLTokenType.REVERSED);
    }

    public boolean isOn(){
        return Boolean.TRUE.equals(getValue());
    }
}
