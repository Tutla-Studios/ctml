package net.tutla.craftytml.client.ctml.element.input;

import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.CTMLElementProperties;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.property.Disabled;
import net.tutla.craftytml.client.ctml.property.MinLength;
import net.tutla.craftytml.client.ctml.property.Pattern;
import net.tutla.craftytml.client.ctml.property.Required;
import net.tutla.craftytml.client.ctml.property.MaxLength;
import net.tutla.craftytml.client.ctml.property.Placeholder;
import net.tutla.craftytml.client.ctml.property.ReadOnly;
import net.tutla.craftytml.client.ctml.property.TabIndex;
import net.tutla.craftytml.client.ctml.property.Value;
import net.tutla.craftytml.client.ctml.style.Length;
import net.tutla.craftytml.client.tusan.CTMLTokenType;

/**
 * Base for user-filled controls. The value lives in the value property, so it always matches the screen. Handles the
 * caret, selection, undo, and disabled/readonly.
 *
 * <p>Only holds state: {@code CTMLControls} handles input and fires the callback when a change is reported.
 */
public abstract class FormControl extends CTMLElement {
    /** Default control look: a dark box with a thin border. */
    protected static final int FIELD_BACKGROUND = 0xFF111827;
    protected static final int FIELD_BORDER = 0xFF6B7280;

    private int caret;
    private int anchor = -1; // the other end of the selection, or below zero where nothing is selected
    private boolean reveal;
    private boolean open; // a list or a picker drawn under it, for the controls that have one

    /** Value and caret at one point, for undo and redo. */
    private record Snapshot(String value, int caret) {}

    private static final int HISTORY = 100;
    private final java.util.ArrayDeque<Snapshot> undone = new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<Snapshot> redone = new java.util.ArrayDeque<>();
    private int typedAt = -1; // where the last plain character went in, so a run of typing is one undo

    private long lastClick;
    private int clicks;

    protected FormControl(String tag, boolean hasChildren, CTMLTokenType open, CTMLTokenType close){
        super(tag, CTMLElementProperties.newElementProperties(), hasChildren, open, close);
    }

    /** The default field style, sized by each control. */
    protected static ElementStyle.Builder field(){
        return DEFAULTS.toBuilder()
                .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE_BLOCK)
                .set(ElementStyle.BACKGROUND_COLOR, FIELD_BACKGROUND)
                .set(ElementStyle.BORDER_WIDTH, 1)
                .set(ElementStyle.BORDER_COLOR, FIELD_BORDER)
                .set(ElementStyle.PADDING_TOP, Length.px(2))
                .set(ElementStyle.PADDING_BOTTOM, Length.px(2))
                .set(ElementStyle.PADDING_LEFT, Length.px(3))
                .set(ElementStyle.PADDING_RIGHT, Length.px(3));
    }

    // ---- the list or picker under it ----

    /** Whether its popup (option list or picker) is open. */
    public boolean isOpen(){
        return open;
    }

    protected void raise(){
        open = true;
    }

    public void close(){
        open = false;
    }

    // ---- state ----

    public boolean isDisabled(){
        return propertyList.propertyFromName("disabled") instanceof Disabled disabled && disabled.isOn();
    }

    public boolean isReadOnly(){
        return propertyList.propertyFromName("readonly") instanceof ReadOnly readonly && readonly.isOn();
    }

    /** False if disabled or readonly. */
    public boolean isEditable(){
        return !isDisabled() && !isReadOnly();
    }

    /** The current value, or "". */
    public String value(){
        return propertyList.propertyFromName("value") instanceof Value value ? value.getText() : "";
    }

    /** Sets the value; returns whether it changed. */
    public boolean setValue(String text){
        String next = text == null ? "" : text;
        if (next.equals(value())) return false;
        updateProperty("value", next, null);
        caret = Math.min(caret, next.length());
        anchor = -1;
        return true;
    }

    /** Caret index; the value's length if never moved. */
    public int caret(){
        return Math.clamp(caret, 0, value().length());
    }

    /** Moves the caret and clears the selection. */
    public void setCaret(int index){
        moveTo(index, false);
    }

    /** Moves the caret. With extend, the selection grows from its anchor; otherwise it is cleared. */
    public void moveTo(int index, boolean extend){
        int next = Math.clamp(index, 0, value().length());
        int was = anchor;
        if (extend) {
            if (anchor < 0) anchor = caret();
        } else {
            anchor = -1;
        }
        if (next == caret && was == anchor) return;
        caret = next;
        reveal = true;
        changed();
    }

    // ---- selection ----

    public boolean hasSelection(){
        return anchor >= 0 && anchor != caret();
    }

    /** Selection start, or the caret if nothing is selected. */
    public int selectionStart(){
        return hasSelection() ? Math.min(anchor, caret()) : caret();
    }

    public int selectionEnd(){
        return hasSelection() ? Math.max(anchor, caret()) : caret();
    }

    public String selectedText(){
        return hasSelection() ? value().substring(selectionStart(), selectionEnd()) : "";
    }

    /** Selects from one index to another, caret at the second. */
    public void select(int from, int to){
        int length = value().length();
        anchor = Math.clamp(from, 0, length);
        caret = Math.clamp(to, 0, length);
        reveal = true;
        changed();
    }

    public void selectAll(){
        select(0, value().length());
    }

    /** Registers a press and returns the click count (1 to 3) for word and line selection. */
    public int click(long now){
        clicks = now - lastClick < 500 ? Math.min(clicks + 1, 3) : 1;
        lastClick = now;
        return clicks;
    }

    /** Selects the word, or run of spaces, at an index. */
    public void selectWordAt(int index){
        String held = value();
        int at = Math.clamp(index, 0, held.length());
        if (held.isEmpty()) return;
        boolean space = Character.isWhitespace(held.charAt(Math.min(at, held.length() - 1)));
        int from = at;
        int to = at;
        while (from > 0 && Character.isWhitespace(held.charAt(from - 1)) == space) from--;
        while (to < held.length() && Character.isWhitespace(held.charAt(to)) == space) to++;
        select(from, to);
    }

    /** Selects the line at an index. */
    public void selectLineAt(int index){
        String held = value();
        int at = Math.clamp(index, 0, held.length());
        int from = held.lastIndexOf('\n', at - 1) + 1;
        int to = held.indexOf('\n', at);
        select(from, to < 0 ? held.length() : to);
    }

    /** Returns and clears whether the caret moved, so the field can scroll to it. */
    public boolean takeReveal(){
        boolean was = reveal;
        reveal = false;
        return was;
    }

    // ---- validity ----

    public boolean isRequired(){
        return propertyList.propertyFromName("required") instanceof Required required && required.isOn();
    }

    /**
     * Whether the value passes required, minlength, maxlength and pattern. Nothing enforces it; it's for hosts to
     * check. Disabled controls are always valid.
     */
    public boolean isValid(){
        if (isDisabled()) return true;
        String held = value();
        if (isRequired() && held.isEmpty()) return false;
        if (held.isEmpty() || !isTextField()) return true;

        if (propertyList.propertyFromName("minlength") instanceof MinLength min && held.length() < min.getLimit()) return false;
        if (propertyList.propertyFromName("maxlength") instanceof MaxLength max && held.length() > max.getLimit()) return false;
        if (propertyList.propertyFromName("pattern") instanceof Pattern pattern && pattern.hasValue()) {
            try {
                if (!java.util.regex.Pattern.matches(pattern.getStringValue(), held)) return false;
            } catch (java.util.regex.PatternSyntaxException e) {
                // a pattern that does not compile says nothing, the way a browser ignores one
            }
        }
        return true;
    }

    // ---- what it shows ----

    /** Whether it takes text. */
    public boolean isTextField(){
        return false;
    }

    /** Whether it takes newlines. */
    public boolean isMultiline(){
        return false;
    }

    /** Whether the placeholder is showing (value empty). */
    public boolean showsPlaceholder(){
        return false;
    }

    /** The placeholder, or "". */
    protected String placeholder(){
        return propertyList.propertyFromName("placeholder") instanceof Placeholder text && text.hasValue()
                ? resolve(text.getStringValue())
                : "";
    }

    /** Tabbable in markup order unless disabled. */
    @Override
    public int defaultTabIndex(){
        return isDisabled() ? TabIndex.UNSET : 0;
    }

    // ---- editing ----

    /** Whether a typed character is accepted. */
    protected boolean accepts(int codePoint){
        return codePoint >= 32 && codePoint != 127;
    }

    /** Applies a new value and caret as one undoable edit. */
    private void edit(String next, int at, boolean typing){
        Snapshot before = new Snapshot(value(), caret());
        // a run of typed characters, each going in where the last one ended, is a single step back
        if (!(typing && typedAt == before.caret() && !undone.isEmpty())) {
            undone.push(before);
            while (undone.size() > HISTORY) undone.removeLast();
        }
        redone.clear();
        updateProperty("value", next, null);
        caret = Math.clamp(at, 0, next.length());
        anchor = -1;
        typedAt = typing ? caret : -1;
        reveal = true;
    }

    /** Deletes the selection as one edit. Returns whether anything was selected. */
    public boolean deleteSelection(){
        if (!isTextField() || !isEditable() || !hasSelection()) return false;
        String held = value();
        int from = selectionStart();
        edit(held.substring(0, from) + held.substring(selectionEnd()), from, false);
        return true;
    }

    /**
     * Inserts text at the caret over the selection, dropping unaccepted characters. Returns whether anything changed.
     */
    public boolean insert(String text){
        if (!isTextField() || !isEditable() || text == null || text.isEmpty()) return false;

        StringBuilder taken = new StringBuilder();
        text.codePoints().forEach(each -> {
            if (each == '\r') return;
            if (each == '\n' ? isMultiline() : accepts(each)) taken.appendCodePoint(each);
        });
        if (taken.isEmpty()) return false;

        String held = value();
        int from = selectionStart();
        int to = selectionEnd();
        int room = (propertyList.propertyFromName("maxlength") instanceof MaxLength max ? max.getLimit() : Integer.MAX_VALUE)
                - (held.length() - (to - from));
        if (room <= 0) return false;
        String added = taken.length() > room ? taken.substring(0, room) : taken.toString();

        edit(held.substring(0, from) + added + held.substring(to), from + added.length(),
                added.length() == 1 && from == to);
        return true;
    }

    /** Deletes the selection or the character before the caret. */
    public boolean backspace(){
        if (hasSelection()) return deleteSelection();
        int at = caret();
        if (!isTextField() || !isEditable() || at == 0) return false;
        String held = value();
        int from = at - Character.charCount(held.codePointBefore(at));
        edit(held.substring(0, from) + held.substring(at), from, false);
        return true;
    }

    /** Deletes the selection or the character after the caret. */
    public boolean delete(){
        if (hasSelection()) return deleteSelection();
        String held = value();
        int at = caret();
        if (!isTextField() || !isEditable() || at >= held.length()) return false;
        edit(held.substring(0, at) + held.substring(at + Character.charCount(held.codePointAt(at))), at, false);
        return true;
    }

    /** Deletes the selection or the word before/after the caret. Returns whether anything changed. */
    public boolean deleteWord(int direction){
        if (hasSelection()) return deleteSelection();
        if (!isTextField() || !isEditable()) return false;
        String held = value();
        int at = caret();
        int edge = wordEdge(direction);
        if (edge == at) return false;
        int from = Math.min(at, edge);
        edit(held.substring(0, from) + held.substring(Math.max(at, edge)), from, false);
        return true;
    }

    /** Undoes the last edit; returns whether there was one. */
    public boolean undo(){
        if (!isEditable() || undone.isEmpty()) return false;
        redone.push(new Snapshot(value(), caret()));
        return restore(undone.pop());
    }

    public boolean redo(){
        if (!isEditable() || redone.isEmpty()) return false;
        undone.push(new Snapshot(value(), caret()));
        return restore(redone.pop());
    }

    private boolean restore(Snapshot snapshot){
        updateProperty("value", snapshot.value(), null);
        caret = Math.clamp(snapshot.caret(), 0, snapshot.value().length());
        anchor = -1;
        typedAt = -1;
        reveal = true;
        return true;
    }

    // ---- moving ----

    /** Moves the caret by a character or word. Without extend, a selection collapses to the edge in that direction. */
    public void step(int direction, boolean word, boolean extend){
        if (!extend && !word && hasSelection()) {
            moveTo(direction < 0 ? selectionStart() : selectionEnd(), false);
            return;
        }
        String held = value();
        int at = caret();
        int target = at;
        if (word) target = wordEdge(direction);
        else if (direction < 0 && at > 0) target = at - Character.charCount(held.codePointBefore(at));
        else if (direction > 0 && at < held.length()) target = at + Character.charCount(held.codePointAt(at));
        moveTo(target, extend);
    }

    /** Where a word step lands: past spaces, then to the end of the word. */
    private int wordEdge(int direction){
        String held = value();
        int at = caret();
        if (direction < 0) {
            while (at > 0 && Character.isWhitespace(held.charAt(at - 1))) at--;
            while (at > 0 && !Character.isWhitespace(held.charAt(at - 1))) at--;
        } else {
            while (at < held.length() && Character.isWhitespace(held.charAt(at))) at++;
            while (at < held.length() && !Character.isWhitespace(held.charAt(at))) at++;
        }
        return at;
    }

    /** Start and end of the caret's line, as value indexes. */
    public int lineStart(){
        return value().lastIndexOf('\n', caret() - 1) + 1;
    }

    public int lineEnd(){
        int end = value().indexOf('\n', caret());
        return end < 0 ? value().length() : end;
    }

    /** Moves the caret a line up or down, keeping its column where possible. */
    public void line(int direction, boolean extend){
        if (!isMultiline()) return;
        String held = value();
        int column = caret() - lineStart();
        if (direction < 0) {
            int start = lineStart();
            if (start == 0) { moveTo(0, extend); return; }
            int before = held.lastIndexOf('\n', start - 2) + 1;
            moveTo(Math.min(before + column, start - 1), extend);
        } else {
            int end = lineEnd();
            if (end >= held.length()) { moveTo(held.length(), extend); return; }
            int next = end + 1;
            int stop = held.indexOf('\n', next);
            moveTo(Math.min(next + column, stop < 0 ? held.length() : stop), extend);
        }
    }
}
