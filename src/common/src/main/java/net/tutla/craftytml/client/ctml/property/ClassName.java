package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * The tailwind-style class list. Setting it replaces everything the previous classes set; to add or remove one class,
 * edit the string.
 *
 * @ctml.on any element
 * @ctml.example class="flex flex-col gap-2 bg-slate-800 hover:bg-slate-700"
 */
public class ClassName extends ElementProperty {
    public ClassName(){
        super("class", ElementPropertyType.STRING, CTMLTokenType.CLASS);
    }

    public String getStringValue(){
        return (String) getValue();
    }
}
