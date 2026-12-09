package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Stored so scripts can read it back, but ignored: there is no datalist.
 *
 * @ctml.on input
 * @ctml.example <input type="text" list="choices">
 */
public class ListId extends ElementProperty {
    public ListId(){
        super("list", ElementPropertyType.STRING, CTMLTokenType.LIST);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
