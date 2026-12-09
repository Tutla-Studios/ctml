package net.tutla.craftytml.client.ctml.element.input;

import net.tutla.craftytml.client.ctml.CTMLDiagnostics;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.craftytml.client.ctml.property.Alpha;
import net.tutla.craftytml.client.ctml.property.Checked;
import net.tutla.craftytml.client.ctml.property.Max;
import net.tutla.craftytml.client.ctml.property.Min;
import net.tutla.craftytml.client.ctml.property.Size;
import net.tutla.craftytml.client.ctml.property.Step;
import net.tutla.craftytml.client.ctml.property.TabIndex;
import net.tutla.craftytml.client.ctml.property.Type;
import net.tutla.craftytml.client.ctml.style.Length;
import net.tutla.craftytml.client.tusan.CTMLTokenType;
import net.tutla.tums.tusan.TusanContext;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;

/**
 * A form input whose behaviour is set by type: text, password, email, search, url, tel, number, checkbox, radio, range,
 * button, submit, reset, date, color or hidden. Unknown types act as text.
 *
 * <p>date holds yyyy-mm-dd and opens a calendar (arrows: days/weeks, page up/down: months, enter: pick). color holds
 * #rrggbb, or #rrggbbaa with the alpha property, and opens a picker that also takes typed hex. Both fire INPUT on every
 * change, drags included. min, max and step don't apply to them.
 *
 * <p>State is written back to properties: value for text, numbers and ranges; checked for checkboxes and radios. The
 * callback gets a {@link net.tutla.craftytml.client.dom.CTMLCallback} of type INPUT on every change, and on button
 * presses.
 *
 * <p>Text types are single-line and scroll to the caret. They support selection (shift+arrows/home/end, drag, ctrl+A,
 * double/triple click), ctrl+C/X/V (password won't copy) and ctrl+Z/Y/shift+Z. number accepts only digits, minus and a
 * point; up/down step it. Checking a radio unchecks others with the same name.
 *
 * <p>isValid checks required, length, pattern and number/email/url format; nothing enforces it. Form, file and virtual
 * keyboard attributes are kept but ignored.
 *
 * <p>All are tabbable unless disabled; hidden takes no room.
 *
 * @ctml.group input
 * @ctml.properties type, value, placeholder, checked, name, min, max, step, alpha, maxlength, minlength, size, pattern, required, autofocus, disabled, readonly, callback, tabindex
 * @ctml.example <input type="text" class="w-32" placeholder="your name" callback="nameChanged">
 */
public class Input extends FormControl {
    public enum Kind {
        TEXT, PASSWORD, EMAIL, SEARCH, URL, TEL, NUMBER, CHECKBOX, RADIO, RANGE, HIDDEN, BUTTON, SUBMIT, RESET, DATE, COLOR
    }

    private static final int MARK_SIZE = 10;
    private static final int RANGE_LENGTH = 100;

    private static final ElementStyle TEXT_DEFAULTS = field()
            .set(ElementStyle.WIDTH, Length.px(120))
            .set(ElementStyle.OVERFLOW_X, ElementStyle.Overflow.HIDDEN)
            .set(ElementStyle.WHITE_SPACE, ElementStyle.WhiteSpace.PRE) // spaces typed are spaces kept
            .set(ElementStyle.TEXT_ALIGN, ElementStyle.TextAlign.LEFT)
            .build();

    private static final ElementStyle BUTTON_DEFAULTS = field()
            .set(ElementStyle.BACKGROUND_COLOR, 0xFF374151)
            .set(ElementStyle.PADDING_LEFT, Length.px(6))
            .set(ElementStyle.PADDING_RIGHT, Length.px(6))
            .set(ElementStyle.TEXT_ALIGN, ElementStyle.TextAlign.CENTER)
            .set(ElementStyle.WHITE_SPACE, ElementStyle.WhiteSpace.PRE)
            .build();

    private static final ElementStyle CHECKBOX_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE_BLOCK)
            .set(ElementStyle.WIDTH, Length.px(MARK_SIZE))
            .set(ElementStyle.HEIGHT, Length.px(MARK_SIZE))
            .set(ElementStyle.BACKGROUND_COLOR, FIELD_BACKGROUND)
            .set(ElementStyle.BORDER_WIDTH, 1)
            .set(ElementStyle.BORDER_COLOR, FIELD_BORDER)
            .build();

    private static final ElementStyle RADIO_DEFAULTS = CHECKBOX_DEFAULTS.toBuilder()
            .set(ElementStyle.BORDER_RADIUS, MARK_SIZE / 2)
            .build();

    private static final ElementStyle RANGE_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE_BLOCK)
            .set(ElementStyle.WIDTH, Length.px(RANGE_LENGTH))
            .set(ElementStyle.HEIGHT, Length.px(MARK_SIZE))
            .build();

    /** Date box with room on the right for the calendar icon. */
    private static final ElementStyle DATE_DEFAULTS = field()
            .set(ElementStyle.WIDTH, Length.px(92))
            .set(ElementStyle.PADDING_RIGHT, Length.px(14))
            .set(ElementStyle.OVERFLOW_X, ElementStyle.Overflow.HIDDEN)
            .set(ElementStyle.WHITE_SPACE, ElementStyle.WhiteSpace.PRE)
            .set(ElementStyle.TEXT_ALIGN, ElementStyle.TextAlign.LEFT)
            .build();

    /** Just a colour swatch, no padding. */
    private static final ElementStyle COLOR_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.INLINE_BLOCK)
            .set(ElementStyle.WIDTH, Length.px(28))
            .set(ElementStyle.HEIGHT, Length.px(14))
            .set(ElementStyle.BORDER_WIDTH, 1)
            .set(ElementStyle.BORDER_COLOR, FIELD_BORDER)
            .build();

    private static final ElementStyle HIDDEN_DEFAULTS = DEFAULTS.toBuilder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.NONE)
            .build();

    public Input(){
        super("input", false, CTMLTokenType.INPUT, CTMLTokenType.INPUT_CLOSING);
    }

    /** The type, or TEXT if missing or unknown. */
    public Kind kind(){
        String written = propertyList.propertyFromName("type") instanceof Type type ? type.getKind() : "text";
        try {
            return Kind.valueOf(written.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Kind.TEXT;
        }
    }

    @Override
    public void updateProperty(String name, Object value, TusanContext ctx){
        super.updateProperty(name, value, ctx);
        if (name.equals("type") && propertyList.propertyFromName("type") instanceof Type type) {
            String written = type.getKind();
            boolean known = false;
            for (Kind each : Kind.values()) known |= each.name().equalsIgnoreCase(written);
            if (!known) {
                CTMLDiagnostics.warn("UnknownInputType", "<input> has the type \"" + written
                        + "\", which is not one it has: it is read as text", ctx);
            }
        }
    }

    @Override
    public ElementStyle defaultStyle(){
        return switch (kind()) {
            case CHECKBOX -> CHECKBOX_DEFAULTS;
            case RADIO -> RADIO_DEFAULTS;
            case RANGE -> RANGE_DEFAULTS;
            case HIDDEN -> HIDDEN_DEFAULTS;
            case BUTTON, SUBMIT, RESET -> BUTTON_DEFAULTS;
            case DATE -> DATE_DEFAULTS;
            case COLOR -> COLOR_DEFAULTS;
            default -> sized();
        };
    }

    /** Text field width from size, at about six pixels per character. */
    private ElementStyle sized(){
        int chars = propertyList.propertyFromName("size") instanceof Size size ? size.getChars() : 0;
        if (chars <= 0) return TEXT_DEFAULTS;
        return TEXT_DEFAULTS.toBuilder().set(ElementStyle.WIDTH, Length.px(chars * 6 + 8)).build();
    }

    @Override
    public boolean isTextField(){
        return switch (kind()) {
            case TEXT, PASSWORD, EMAIL, SEARCH, URL, TEL, NUMBER -> true;
            default -> false;
        };
    }

    /** Button inputs fire INPUT when pressed. */
    @Override
    public boolean firesInput(){
        return isPressed() && !isDisabled();
    }

    @Override
    public int defaultTabIndex(){
        return kind() == Kind.HIDDEN ? TabIndex.UNSET : super.defaultTabIndex();
    }

    @Override
    protected boolean accepts(int codePoint){
        if (kind() != Kind.NUMBER) return super.accepts(codePoint);
        return (codePoint >= '0' && codePoint <= '9') || codePoint == '-' || codePoint == '.';
    }

    @Override
    public boolean showsPlaceholder(){
        if (kind() == Kind.DATE) return value().isEmpty();
        return isTextField() && value().isEmpty() && !placeholder().isEmpty();
    }

    /**
     * The shown text: value, placeholder, or stars for a password. Empty shows a space so the line keeps its height.
     */
    @Override
    public String shownText(){
        Kind kind = kind();
        if (isPressed()) return value();
        if (kind == Kind.DATE) return value().isEmpty() ? (placeholder().isEmpty() ? "yyyy-mm-dd" : placeholder()) : value();
        if (!isTextField()) return null;

        String held = value();
        if (held.isEmpty()) return showsPlaceholder() ? placeholder() : " ";
        return kind == Kind.PASSWORD ? "*".repeat(held.codePointCount(0, held.length())) : held;
    }

    /** Whether it's a button, submit or reset. */
    public boolean isPressed(){
        Kind kind = kind();
        return kind == Kind.BUTTON || kind == Kind.SUBMIT || kind == Kind.RESET;
    }

    @Override
    public boolean isValid(){
        if (isDisabled()) return true;
        Kind kind = kind();
        if (isRequired() && (kind == Kind.CHECKBOX || kind == Kind.RADIO)) return isChecked();

        String held = value();
        if (!super.isValid()) return false;
        if (held.isEmpty()) return true;

        try {
            switch (kind) {
                case NUMBER -> {
                    float number = Float.parseFloat(held.strip());
                    if (bounded("min") && number < lowest()) return false;
                    if (bounded("max") && number > highest()) return false;
                }
                case EMAIL -> {
                    int at = held.indexOf('@');
                    if (at < 1 || at == held.length() - 1 || held.indexOf('@', at + 1) >= 0) return false;
                }
                case URL -> {
                    if (!held.matches("[A-Za-z][A-Za-z0-9+.-]*:.+")) return false;
                }
                case DATE -> {
                    if (date() == null) return false;
                }
                case COLOR -> {
                    if (ColorMath.parse(held) < 0) return false;
                }
                default -> {}
            }
        } catch (NumberFormatException e) {
            return false;
        }
        return true;
    }

    // ---- date ----

    private YearMonth viewing;
    private LocalDate cursor;

    /** The date held, or null if empty or not yyyy-mm-dd. */
    public LocalDate date(){
        try {
            return LocalDate.parse(value().strip());
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** Sets the date, or clears it for null. Returns whether it changed. */
    public boolean setDate(LocalDate date){
        return setValue(date == null ? "" : date.toString());
    }

    /** The month the open calendar shows. */
    public YearMonth viewing(){
        return viewing == null ? YearMonth.now() : viewing;
    }

    public void view(YearMonth month){
        viewing = month;
    }

    /** The day the keyboard cursor is on in the open calendar. */
    public LocalDate cursor(){
        return cursor == null ? LocalDate.now() : cursor;
    }

    /** Moves the keyboard cursor to a day, and the calendar to its month. */
    public void moveCursor(LocalDate day){
        cursor = day;
        viewing = YearMonth.from(day);
    }

    // ---- colour ----

    private float hue;
    private float saturation;
    private float brightness;
    private int mode; // which way of picking the open picker is showing
    private String typedHex; // what has been typed into the picker's hex field, or null while nothing has

    /** The colour as 0xRRGGBB; black if empty. */
    public int rgb(){
        int read = ColorMath.parse(value());
        return read < 0 ? 0 : read;
    }

    /** Whether the alpha property is set. */
    public boolean hasAlpha(){
        return propertyList.propertyFromName("alpha") instanceof Alpha alpha && alpha.isOn();
    }

    /** Opacity 0 to 1; always 1 without alpha. */
    public float alpha(){
        return hasAlpha() && !value().isEmpty() ? ColorMath.parseAlpha(value()) / 255.0f : 1.0f;
    }

    /** The colour as 0xAARRGGBB. */
    public int argb(){
        return (Math.round(alpha() * 255) << 24) | rgb();
    }

    /** Hex text for a colour, with alpha appended if it has alpha. */
    private String written(int rgb){
        return hasAlpha() ? ColorMath.hex(rgb, Math.round(alpha() * 255)) : ColorMath.hex(rgb);
    }

    /** Sets the colour, keeping alpha. Returns whether it changed. */
    public boolean setRgb(int rgb){
        boolean moved = setValue(written(rgb));
        syncHsv();
        typedHex = null;
        return moved;
    }

    /** Sets opacity 0 to 1. Returns whether it changed; never does without alpha. */
    public boolean setAlpha(float alpha){
        if (!hasAlpha()) return false;
        typedHex = null;
        return setValue(ColorMath.hex(rgb(), Math.round(Math.clamp(alpha, 0.0f, 1.0f) * 255)));
    }

    /** Recomputes HSV from the colour, keeping the hue for greys. */
    private void syncHsv(){
        float[] hsv = ColorMath.rgbToHsv(rgb());
        if (hsv[1] > 0.0f && hsv[2] > 0.0f) hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
    }

    public float hue(){ return hue; }
    public float saturation(){ return saturation; }
    public float brightness(){ return brightness; }

    /** Sets the colour from HSV (each 0 to 1). Returns whether it changed. */
    public boolean setHsv(float hue, float saturation, float brightness){
        this.hue = Math.clamp(hue, 0.0f, 1.0f);
        this.saturation = Math.clamp(saturation, 0.0f, 1.0f);
        this.brightness = Math.clamp(brightness, 0.0f, 1.0f);
        typedHex = null;
        return setValue(written(ColorMath.hsvToRgb(this.hue, this.saturation, this.brightness)));
    }

    public int mode(){ return mode; }

    public void setMode(int mode){
        this.mode = Math.floorMod(mode, 4);
    }

    /** Hex typed in the picker since last applied, or null. */
    public String typedHex(){
        return typedHex;
    }

    /** Types a hex digit into the picker. Returns whether it was accepted. */
    public boolean typeHex(int codePoint){
        if (!Character.isLetterOrDigit(codePoint) && codePoint != '#') return false;
        if (codePoint == '#') return true;
        if (Character.digit(codePoint, 16) < 0) return false;
        String held = typedHex == null ? "" : typedHex;
        if (held.length() >= (hasAlpha() ? 8 : 6)) return true;
        typedHex = held + Character.toLowerCase((char) codePoint);
        return true;
    }

    public void backspaceHex(){
        if (typedHex == null) return;
        typedHex = typedHex.length() <= 1 ? null : typedHex.substring(0, typedHex.length() - 1);
    }

    /** Applies the typed hex if valid. Returns whether the colour changed. */
    public boolean applyHex(){
        int read = ColorMath.parse(typedHex);
        // four digits or eight say the opacity too, and are only believed by a colour that carries one
        boolean says = typedHex != null && (typedHex.length() == 4 || typedHex.length() == 8);
        int alpha = ColorMath.parseAlpha(typedHex);
        typedHex = null;
        if (read < 0) return false;
        if (!hasAlpha() || !says) return setRgb(read);
        boolean moved = setValue(ColorMath.hex(read, alpha));
        syncHsv();
        return moved;
    }

    // ---- the popups ----

    /** Opens the calendar or colour picker at the current value. */
    public void openPicker(){
        if (!isEditable()) return;
        LocalDate day = date();
        cursor = day != null ? day : LocalDate.now();
        viewing = YearMonth.from(cursor);
        syncHsv();
        typedHex = null;
        raise();
    }

    // ---- checkbox and radio ----

    public boolean isChecked(){
        return propertyList.propertyFromName("checked") instanceof Checked checked && checked.isOn();
    }

    /** Checks or unchecks; returns whether it changed. */
    public boolean setChecked(boolean on){
        if (on == isChecked()) return false;
        updateProperty("checked", on, null);
        return true;
    }

    // ---- number and range ----

    public int lowest(){
        return propertyList.propertyFromName("min") instanceof Min min ? min.getLimit(0) : 0;
    }

    public int highest(){
        return propertyList.propertyFromName("max") instanceof Max max ? max.getLimit(RANGE_LENGTH) : RANGE_LENGTH;
    }

    public int amount(){
        return propertyList.propertyFromName("step") instanceof Step step ? step.getAmount() : 1;
    }

    /** Whether min or max was set for this number. */
    private boolean bounded(String name){
        return propertyList.propertyFromName(name) != null && propertyList.propertyFromName(name).hasValue();
    }

    /** A range's value as an int within its limits; the midpoint if empty. */
    public int position(){
        int low = lowest();
        int high = Math.max(low, highest());
        try {
            return Math.clamp(Math.round(Float.parseFloat(value().strip())), low, high);
        } catch (NumberFormatException e) {
            return low + (high - low) / 2;
        }
    }

    /** A range's position, 0 to 1. */
    public float share(){
        int low = lowest();
        int high = Math.max(low, highest());
        return high == low ? 0.0f : (position() - low) / (float) (high - low);
    }

    /** Sets a range to a share of its track, snapped to step. Returns whether it moved. */
    public boolean slideTo(float share){
        int low = lowest();
        int high = Math.max(low, highest());
        int step = amount();
        int raw = low + Math.round(Math.clamp(share, 0.0f, 1.0f) * (high - low));
        int snapped = low + Math.round((raw - low) / (float) step) * step;
        return setValue(String.valueOf(Math.clamp(snapped, low, high)));
    }

    /** Moves a range or number by whole steps. Returns whether it moved. */
    public boolean nudge(int steps){
        if (!isEditable()) return false;
        Kind kind = kind();
        if (kind != Kind.RANGE && kind != Kind.NUMBER) return false;

        int now;
        if (kind == Kind.RANGE) {
            now = position();
        } else {
            try {
                now = Math.round(Float.parseFloat(value().strip()));
            } catch (NumberFormatException e) {
                now = bounded("min") ? lowest() : 0;
            }
        }

        long next = (long) now + (long) steps * amount();
        if (kind == Kind.RANGE || bounded("min")) next = Math.max(next, lowest());
        if (kind == Kind.RANGE || bounded("max")) next = Math.min(next, Math.max(lowest(), highest()));
        boolean moved = setValue(String.valueOf(next));
        if (moved) setCaret(value().length());
        return moved;
    }
}
