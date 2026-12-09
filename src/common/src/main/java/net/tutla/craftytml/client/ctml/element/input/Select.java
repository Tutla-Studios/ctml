package net.tutla.craftytml.client.ctml.element.input;

import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.style.Length;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

import java.util.ArrayList;
import java.util.List;

/**
 * A dropdown of options. A click opens the list; up/down change the choice without opening it.
 *
 * <p>value is rewritten with the chosen option's value, and the callback gets a {@link
 * net.tutla.craftytml.client.dom.CTMLCallback} of type INPUT after each change. The open list draws over everything and
 * isn't styled by classes. Starts on the selected option, else the one matching value, else the first.
 *
 * @ctml.group input
 * @ctml.properties value, required, autofocus, disabled, callback, tabindex
 * @ctml.example <select class="w-32" callback="pickedFruit"><option value="a" text="Apple"></option><option value="b" text="Bee"></option></select>
 */
public class Select extends FormControl {
    private static final ElementStyle SELECT_DEFAULTS = field()
            .set(ElementStyle.WIDTH, Length.px(120))
            .set(ElementStyle.PADDING_RIGHT, Length.px(14)) // room for the arrow
            .set(ElementStyle.OVERFLOW_X, ElementStyle.Overflow.HIDDEN)
            .set(ElementStyle.WHITE_SPACE, ElementStyle.WhiteSpace.PRE)
            .set(ElementStyle.TEXT_ALIGN, ElementStyle.TextAlign.LEFT)
            .build();

    private int chosen = -1; // an index into the options, or below zero until it has been worked out
    private int highlight;

    public Select(){
        super("select", true, CTMLTokenType.SELECT, CTMLTokenType.SELECT_CLOSING);
    }

    @Override
    public ElementStyle defaultStyle(){
        return SELECT_DEFAULTS;
    }

    /** The options, in order. */
    public List<Option> options(){
        List<Option> found = new ArrayList<>();
        DOMTreeElement self = domElement();
        if (self == null) return found;
        for (DOMTreeElement child : self.getChildElements()) {
            if (child.getElement() instanceof Option option) found.add(option);
        }
        return found;
    }

    /** Index of the chosen option, or below zero if there are none. */
    public int selectedIndex(){
        List<Option> options = options();
        if (options.isEmpty()) return -1;
        if (chosen >= 0 && chosen < options.size()) return chosen;

        String named = value();
        int marked = -1;
        for (int i = 0; i < options.size(); i++) {
            if (!named.isEmpty() && options.get(i).choice().equals(named)) return chosen = i;
            if (marked < 0 && options.get(i).isMarked()) marked = i;
        }
        return chosen = Math.max(marked, 0);
    }

    /** Chooses the option at index; returns whether it changed. */
    public boolean choose(int index){
        List<Option> options = options();
        if (options.isEmpty() || !isEditable()) return false;

        int next = Math.clamp(index, 0, options.size() - 1);
        if (options.get(next).isDisabled()) return false;
        boolean moved = next != selectedIndex();
        chosen = next;
        setValue(options.get(next).choice());
        if (moved) changed();
        return moved;
    }

    @Override
    public String shownText(){
        int at = selectedIndex();
        return at < 0 ? " " : options().get(at).label();
    }

    public void open(){
        if (!isEditable() || options().isEmpty()) return;
        raise();
        highlight = Math.max(0, selectedIndex());
    }

    /** The option the keyboard is on while open. */
    public int highlighted(){
        return highlight;
    }

    public void highlight(int index){
        highlight = Math.clamp(index, 0, Math.max(0, options().size() - 1));
    }
}
