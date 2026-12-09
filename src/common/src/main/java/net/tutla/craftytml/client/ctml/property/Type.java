package net.tutla.craftytml.client.ctml.property;

import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementPropertyType;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * The input kind: text, password, email, search, url, tel, number, checkbox, radio, range, hidden, button, submit,
 * reset, date or color. submit and reset act as plain buttons. Unknown types act as text.
 *
 * @ctml.on input
 * @ctml.example <input type="checkbox">
 */
public class Type extends ElementProperty {
    public Type(){
        super("type", ElementPropertyType.STRING, CTMLTokenType.TYPE);
    }

    /** The type in lower case, or "text". */
    public String getKind(){
        return getValue() instanceof String kind ? kind.strip().toLowerCase(java.util.Locale.ROOT) : "text";
    }
}
