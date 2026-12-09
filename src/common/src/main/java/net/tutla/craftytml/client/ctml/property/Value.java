package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;
import net.tutla.tums.tusan.TusanContext;

/**
 * The element's value. On a list item it's the item's number, which later items count on from. On an input, textarea or
 * option it's the current value, updated as the user edits it.
 *
 * <p>Stored as text: value=7 and value="7" are the same.
 *
 * @ctml.on li, input, textarea, select, option
 * @ctml.example <input type="text" value="hello">
 */
public class Value extends ElementProperty {
    public Value(){
        super("value", ElementPropertyType.STRING, CTMLTokenType.VALUE);
    }

    @Override
    public void setValue(Object val, TusanContext ctx){
        // every number a script reads is a decimal, so a whole one is written without its ".0"
        if (val instanceof Number number) {
            double each = number.doubleValue();
            val = each == Math.rint(each) && Math.abs(each) < 1e15 ? String.valueOf((long) each) : String.valueOf(each);
        }
        super.setValue(val, ctx);
    }

    /** The value, or "". */
    public String getText(){
        return getValue() instanceof String text ? text : "";
    }

    /** The value as an int, or Integer.MIN_VALUE if missing or not a number. */
    public int getNumber(){
        if (!(getValue() instanceof String text)) return Integer.MIN_VALUE;
        try {
            return (int) Math.round(Double.parseDouble(text.strip()));
        } catch (NumberFormatException e) {
            return Integer.MIN_VALUE;
        }
    }
}
