package net.tutla.craftytml.client.ctml.element.input;

import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.property.Cols;
import net.tutla.craftytml.client.ctml.property.MaxLength;
import net.tutla.craftytml.client.ctml.property.Rows;
import net.tutla.craftytml.client.ctml.style.Length;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

import java.util.Arrays;
import java.util.List;

/**
 * Multi-line text input. value is rewritten as the user types, and the callback gets a {@link
 * net.tutla.craftytml.client.dom.CTMLCallback} of type INPUT after every change. The initial text is the value
 * property, not inner text.
 *
 * <p>Lines break only at typed newlines, never wrap; the box scrolls both ways.
 *
 * <p>Cast {@code getElement()} to TextArea and call {@link #details} for all stats at once, or the single getters.
 * caret-*, placeholder-* and selection-* colour the caret, hint and highlight.
 *
 * <p>Editing and selection keys are the same as text inputs, plus up/down between lines and shift+click to extend.
 *
 * @ctml.group input
 * @ctml.properties value, placeholder, maxlength, minlength, rows, cols, required, autofocus, disabled, readonly, callback, tabindex
 * @ctml.example <textarea class="w-40 h-12" placeholder="notes" callback="notesChanged"></textarea>
 */
public class TextArea extends FormControl {
    private static final ElementStyle AREA_DEFAULTS = field()
            .set(ElementStyle.WIDTH, Length.px(160))
            .set(ElementStyle.HEIGHT, Length.px(48))
            .set(ElementStyle.OVERFLOW_X, ElementStyle.Overflow.AUTO)
            .set(ElementStyle.OVERFLOW_Y, ElementStyle.Overflow.AUTO)
            .set(ElementStyle.WHITE_SPACE, ElementStyle.WhiteSpace.PRE)
            .set(ElementStyle.TEXT_ALIGN, ElementStyle.TextAlign.LEFT)
            .build();

    public TextArea(){
        super("textarea", false, CTMLTokenType.TEXTAREA, CTMLTokenType.TEXTAREA_CLOSING);
    }

    @Override
    public ElementStyle defaultStyle(){
        int lines = propertyList.propertyFromName("rows") instanceof Rows rows ? rows.getLines() : 0;
        int chars = propertyList.propertyFromName("cols") instanceof Cols cols ? cols.getChars() : 0;
        if (lines <= 0 && chars <= 0) return AREA_DEFAULTS;

        // a line is about ten pixels and a character six, with the padding and the frame on top
        ElementStyle.Builder sized = AREA_DEFAULTS.toBuilder();
        if (lines > 0) sized.set(ElementStyle.HEIGHT, Length.px(lines * 10 + 6));
        if (chars > 0) sized.set(ElementStyle.WIDTH, Length.px(chars * 6 + 8));
        return sized.build();
    }

    @Override
    public boolean isTextField(){
        return true;
    }

    @Override
    public boolean isMultiline(){
        return true;
    }

    @Override
    public boolean showsPlaceholder(){
        return value().isEmpty() && !placeholder().isEmpty();
    }

    /** The typed lines, with a space for each empty one so it keeps its height. */
    @Override
    public String shownText(){
        String held = value();
        if (held.isEmpty()) return showsPlaceholder() ? placeholder() : " ";

        String[] lines = held.split("\n", -1);
        StringBuilder shown = new StringBuilder(held.length() + 1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) shown.append('\n');
            shown.append(lines[i].isEmpty() ? " " : lines[i]);
        }
        return shown.toString();
    }

    // ---- what it holds ----

    /** A snapshot of a textarea's state. Rows and columns are 1-based. */
    public record Details(String value, int length, int lines, int words, int caret, int row, int column,
                          int longestLine, int remaining, boolean empty, boolean valid,
                          boolean disabled, boolean readOnly,
                          int selectionStart, int selectionEnd, String selectedText) {}

    /** The value's lines; an empty value is one empty line. */
    public List<String> lines(){
        return Arrays.asList(value().split("\n", -1));
    }

    public int lineCount(){
        return lines().size();
    }

    /** Line at a zero-based index, or "". */
    public String lineText(int index){
        List<String> all = lines();
        return index >= 0 && index < all.size() ? all.get(index) : "";
    }

    /** Zero-based caret line. */
    public int row(){
        String held = value();
        int row = 0;
        for (int i = 0, end = caret(); i < end; i++) if (held.charAt(i) == '\n') row++;
        return row;
    }

    /** Zero-based caret column. */
    public int column(){
        return caret() - lineStart();
    }

    /** Number of whitespace-separated words. */
    public int wordCount(){
        String held = value().strip();
        return held.isEmpty() ? 0 : held.split("\\s+").length;
    }

    /** Length of the longest line. */
    public int longestLine(){
        int longest = 0;
        for (String each : lines()) longest = Math.max(longest, each.length());
        return longest;
    }

    public boolean isEmpty(){
        return value().isEmpty();
    }

    /** Characters left under maxlength, or -1 if unlimited. */
    public int remaining(){
        int limit = propertyList.propertyFromName("maxlength") instanceof MaxLength max ? max.getLimit() : Integer.MAX_VALUE;
        return limit == Integer.MAX_VALUE ? -1 : Math.max(0, limit - value().length());
    }

    public Details details(){
        return new Details(value(), value().length(), lineCount(), wordCount(), caret(), row() + 1, column() + 1,
                longestLine(), remaining(), isEmpty(), isValid(), isDisabled(), isReadOnly(),
                selectionStart(), selectionEnd(), selectedText());
    }
}
