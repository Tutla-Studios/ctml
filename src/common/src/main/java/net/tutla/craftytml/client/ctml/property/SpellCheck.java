package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there is no spell checker.
 *
 * @ctml.on input, textarea
 * @ctml.example <input type="text" spellcheck=false>
 */
public class SpellCheck extends ElementProperty {
    public SpellCheck(){
        super("spellcheck", ElementPropertyType.BOOLEAN, CTMLTokenType.SPELLCHECK);
    }

    public boolean isOn(){
        return Boolean.TRUE.equals(getValue());
    }
}
