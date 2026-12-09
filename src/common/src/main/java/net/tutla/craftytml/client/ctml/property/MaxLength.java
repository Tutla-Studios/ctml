package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Max characters a text field accepts. Typing and pasting stop at it; a longer initial value isn't truncated.
 *
 * @ctml.on input, textarea
 * @ctml.example <input type="text" maxlength=16>
 */
public class MaxLength extends ElementProperty {
    public MaxLength(){
        super("maxlength", ElementPropertyType.INTEGER, CTMLTokenType.MAXLENGTH);
    }

    /** The limit, or Integer.MAX_VALUE if unset. */
    public int getLimit(){
        return getValue() instanceof Integer limit ? Math.max(0, limit) : Integer.MAX_VALUE;
    }
}
