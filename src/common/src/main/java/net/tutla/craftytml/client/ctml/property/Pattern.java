package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Regex the whole value must match to be valid; reported by isValid. An invalid regex is ignored.
 *
 * @ctml.on input
 * @ctml.example <input type="text" pattern="[a-z]+">
 */
public class Pattern extends ElementProperty {
    public Pattern(){
        super("pattern", ElementPropertyType.STRING, CTMLTokenType.PATTERN);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
