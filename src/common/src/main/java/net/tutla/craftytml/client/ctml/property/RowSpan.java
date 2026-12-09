package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * How many rows a cell spans.
 *
 * @ctml.on td, th
 * @ctml.example <td rowspan="3" text="three rows"></td>
 */
public class RowSpan extends ElementProperty {
    public RowSpan(){
        super("rowspan", ElementPropertyType.INTEGER, CTMLTokenType.ROWSPAN);
    }

    public int getSpan(){
        return getValue() instanceof Integer span && span > 0 ? span : 1;
    }
}
