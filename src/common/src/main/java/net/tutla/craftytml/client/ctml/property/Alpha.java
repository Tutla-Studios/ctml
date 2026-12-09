package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Gives a colour input an opacity: its value becomes #rrggbbaa and the picker gains an opacity bar. Without it the
 * colour is #rrggbb and opaque.
 *
 * @ctml.on input
 * @ctml.example <input type="color" alpha value="#38bdf880">
 */
public class Alpha extends ElementProperty {
    public Alpha(){
        super("alpha", ElementPropertyType.BOOLEAN, CTMLTokenType.ALPHA);
    }

    public boolean isOn(){
        return Boolean.TRUE.equals(getValue());
    }
}
