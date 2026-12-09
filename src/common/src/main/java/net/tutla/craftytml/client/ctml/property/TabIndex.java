package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Tab order, as in html: 0 is markup order, positive goes first in ascending order, negative removes it from tabbing
 * but keeps it click-focusable.
 *
 * @ctml.on any element
 * @ctml.example tabindex="-1"
 */
public class TabIndex extends ElementProperty {
    /** Value when unset, distinct from 0. */
    public static final int UNSET = Integer.MIN_VALUE;

    public TabIndex(){
        super("tabindex", ElementPropertyType.INTEGER, CTMLTokenType.TABINDEX);
    }

    public int getIndex(){
        return getValue() instanceof Integer index ? index : UNSET;
    }
}
