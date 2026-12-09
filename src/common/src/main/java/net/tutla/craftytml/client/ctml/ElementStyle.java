package net.tutla.craftytml.client.ctml;

import net.tutla.craftytml.client.ctml.style.BackgroundImage;
import net.tutla.craftytml.client.ctml.style.Gradient;
import net.tutla.craftytml.client.ctml.style.Length;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every style an element can have, named after its css property. Each is a typed Key indexing a flat array, so a new
 * style is one line. Null means unset; the renderer picks the fallback.
 */
public final class ElementStyle {
    private static final List<Key<?>> KEYS = new ArrayList<>();
    private static final Map<String, Key<?>> KEYS_BY_NAME = new HashMap<>();

    // layout
    public static final Key<Display> DISPLAY = key("display", Display.class);
    public static final Key<Position> POSITION = key("position", Position.class);
    public static final Key<Length> TOP = key("top", Length.class);
    public static final Key<Length> RIGHT = key("right", Length.class);
    public static final Key<Length> BOTTOM = key("bottom", Length.class);
    public static final Key<Length> LEFT = key("left", Length.class);
    public static final Key<Integer> Z_INDEX = key("z-index", Integer.class);
    public static final Key<Floating> FLOAT = key("float", Floating.class);
    public static final Key<Clear> CLEAR = key("clear", Clear.class);

    // box size
    public static final Key<Length> WIDTH = key("width", Length.class);
    public static final Key<Length> HEIGHT = key("height", Length.class);
    public static final Key<Length> MIN_WIDTH = key("min-width", Length.class);
    public static final Key<Length> MIN_HEIGHT = key("min-height", Length.class);
    public static final Key<Length> MAX_WIDTH = key("max-width", Length.class);
    public static final Key<Length> MAX_HEIGHT = key("max-height", Length.class);
    public static final Key<BoxSizing> BOX_SIZING = key("box-sizing", BoxSizing.class);

    // box margin
    public static final Key<Length> MARGIN_TOP = key("margin-top", Length.class);
    public static final Key<Length> MARGIN_RIGHT = key("margin-right", Length.class);
    public static final Key<Length> MARGIN_BOTTOM = key("margin-bottom", Length.class);
    public static final Key<Length> MARGIN_LEFT = key("margin-left", Length.class);

    // box padding
    public static final Key<Length> PADDING_TOP = key("padding-top", Length.class);
    public static final Key<Length> PADDING_RIGHT = key("padding-right", Length.class);
    public static final Key<Length> PADDING_BOTTOM = key("padding-bottom", Length.class);
    public static final Key<Length> PADDING_LEFT = key("padding-left", Length.class);

    // box border
    public static final Key<Integer> BORDER_TOP_WIDTH = key("border-top-width", Integer.class);
    public static final Key<Integer> BORDER_RIGHT_WIDTH = key("border-right-width", Integer.class);
    public static final Key<Integer> BORDER_BOTTOM_WIDTH = key("border-bottom-width", Integer.class);
    public static final Key<Integer> BORDER_LEFT_WIDTH = key("border-left-width", Integer.class);
    public static final Key<Integer> BORDER_TOP_COLOR = key("border-top-color", Integer.class);
    public static final Key<Integer> BORDER_RIGHT_COLOR = key("border-right-color", Integer.class);
    public static final Key<Integer> BORDER_BOTTOM_COLOR = key("border-bottom-color", Integer.class);
    public static final Key<Integer> BORDER_LEFT_COLOR = key("border-left-color", Integer.class);
    public static final Key<BorderStyle> BORDER_TOP_STYLE = key("border-top-style", BorderStyle.class);
    public static final Key<BorderStyle> BORDER_RIGHT_STYLE = key("border-right-style", BorderStyle.class);
    public static final Key<BorderStyle> BORDER_BOTTOM_STYLE = key("border-bottom-style", BorderStyle.class);
    public static final Key<BorderStyle> BORDER_LEFT_STYLE = key("border-left-style", BorderStyle.class);
    public static final Key<Integer> BORDER_RADIUS = key("border-radius", Integer.class);

    // background
    public static final Key<Integer> BACKGROUND_COLOR = key("background-color", Integer.class);
    /** Background image with its size, position and repeat. */
    public static final Key<BackgroundImage> BACKGROUND_IMAGE = key("background-image", BackgroundImage.class);
    /** Background gradient, kept separate from the image so a box can have both. */
    public static final Key<Gradient> BACKGROUND_GRADIENT = key("background-gradient", Gradient.class);
    /** How far the background reaches; TEXT clips it to the glyphs. */
    public static final Key<BackgroundClip> BACKGROUND_CLIP = key("background-clip", BackgroundClip.class);

    // text
    public static final Key<Integer> COLOR = key("color", Integer.class);
    /** Gradient clipped to the text glyphs. */
    public static final Key<Gradient> TEXT_GRADIENT = key("text-gradient", Gradient.class);
    public static final Key<Integer> FONT_SIZE = key("font-size", Integer.class);
    /** Bold text (font-weight; minecraft has only two weights). */
    public static final Key<Boolean> BOLD = key("bold", Boolean.class);
    /** Italic text (font-style). */
    public static final Key<Boolean> ITALIC = key("italic", Boolean.class);
    /** Underlined text. */
    public static final Key<Boolean> UNDERLINE = key("underline", Boolean.class);
    /** Struck-through text. */
    public static final Key<Boolean> STRIKETHROUGH = key("strikethrough", Boolean.class);
    /** Minecraft's drop shadow on text; on or off only. */
    public static final Key<Boolean> TEXT_SHADOW = key("text-shadow", Boolean.class);
    public static final Key<TextAlign> TEXT_ALIGN = key("text-align", TextAlign.class);
    public static final Key<Integer> LINE_HEIGHT = key("line-height", Integer.class);
    public static final Key<Integer> LETTER_SPACING = key("letter-spacing", Integer.class);
    public static final Key<WhiteSpace> WHITE_SPACE = key("white-space", WhiteSpace.class);
    public static final Key<VerticalAlign> VERTICAL_ALIGN = key("vertical-align", VerticalAlign.class);
    public static final Key<TextOverflow> TEXT_OVERFLOW = key("text-overflow", TextOverflow.class);
    public static final Key<WordBreak> WORD_BREAK = key("word-break", WordBreak.class);
    /** Max lines of text, the rest cut with an ellipsis. Unset or 0 means unlimited. */
    public static final Key<Integer> LINE_CLAMP = key("line-clamp", Integer.class);

    // grid
    public static final Key<Tracks> GRID_TEMPLATE_COLUMNS = key("grid-template-columns", Tracks.class);
    public static final Key<Tracks> GRID_TEMPLATE_ROWS = key("grid-template-rows", Tracks.class);
    public static final Key<Tracks> GRID_AUTO_COLUMNS = key("grid-auto-columns", Tracks.class);
    public static final Key<Tracks> GRID_AUTO_ROWS = key("grid-auto-rows", Tracks.class);
    public static final Key<GridFlow> GRID_AUTO_FLOW = key("grid-auto-flow", GridFlow.class);
    public static final Key<Integer> GRID_COLUMN_START = key("grid-column-start", Integer.class);
    public static final Key<Integer> GRID_COLUMN_END = key("grid-column-end", Integer.class);
    /** Columns the grid item spans. */
    public static final Key<Integer> GRID_COLUMN_SPAN = key("grid-column-span", Integer.class);
    public static final Key<Integer> GRID_ROW_START = key("grid-row-start", Integer.class);
    public static final Key<Integer> GRID_ROW_END = key("grid-row-end", Integer.class);
    /** Rows the grid item spans. */
    public static final Key<Integer> GRID_ROW_SPAN = key("grid-row-span", Integer.class);
    public static final Key<AlignItems> JUSTIFY_ITEMS = key("justify-items", AlignItems.class);
    public static final Key<TableLayout> TABLE_LAYOUT = key("table-layout", TableLayout.class);
    public static final Key<BorderCollapse> BORDER_COLLAPSE = key("border-collapse", BorderCollapse.class);
    public static final Key<CaptionSide> CAPTION_SIDE = key("caption-side", CaptionSide.class);
    /** Number of columns the content is split into, and their preferred width. */
    public static final Key<Integer> COLUMN_COUNT = key("column-count", Integer.class);
    public static final Key<Length> COLUMN_WIDTH = key("column-width", Length.class);
    public static final Key<AlignItems> JUSTIFY_SELF = key("justify-self", AlignItems.class);

    // flex
    public static final Key<FlexDirection> FLEX_DIRECTION = key("flex-direction", FlexDirection.class);
    public static final Key<FlexWrap> FLEX_WRAP = key("flex-wrap", FlexWrap.class);
    public static final Key<JustifyContent> JUSTIFY_CONTENT = key("justify-content", JustifyContent.class);
    public static final Key<AlignItems> ALIGN_ITEMS = key("align-items", AlignItems.class);
    public static final Key<Length> ROW_GAP = key("row-gap", Length.class);
    public static final Key<Length> COLUMN_GAP = key("column-gap", Length.class);
    public static final Key<Integer> FLEX_GROW = key("flex-grow", Integer.class);
    public static final Key<Integer> FLEX_SHRINK = key("flex-shrink", Integer.class);
    public static final Key<Length> FLEX_BASIS = key("flex-basis", Length.class);
    public static final Key<AlignContent> ALIGN_CONTENT = key("align-content", AlignContent.class);
    /** Unset means use the container's align-items. */
    public static final Key<AlignItems> ALIGN_SELF = key("align-self", AlignItems.class);
    public static final Key<Integer> ORDER = key("order", Integer.class);

    // overflow
    public static final Key<Overflow> OVERFLOW_X = key("overflow-x", Overflow.class);
    public static final Key<Overflow> OVERFLOW_Y = key("overflow-y", Overflow.class);

    // scrollbars: a ctml invention, loosely after css scrollbar-width / scrollbar-color / scrollbar-gutter
    /** Hides the scrollbars; the box still scrolls. */
    public static final Key<Boolean> SCROLLBAR_HIDDEN = key("scrollbar-hidden", Boolean.class);
    /** Scrollbar thickness in gui pixels. */
    public static final Key<Integer> SCROLLBAR_WIDTH = key("scrollbar-width", Integer.class);
    /** Scrollbar thumb colour. */
    public static final Key<Integer> SCROLLBAR_THUMB_COLOR = key("scrollbar-thumb-color", Integer.class);
    /** Scrollbar track colour. */
    public static final Key<Integer> SCROLLBAR_TRACK_COLOR = key("scrollbar-track-color", Integer.class);
    /** Corner radius of the thumb and track. */
    public static final Key<Integer> SCROLLBAR_RADIUS = key("scrollbar-radius", Integer.class);
    /** Whether room is reserved for scrollbars, on the far edge or both. */
    public static final Key<ScrollbarGutter> SCROLLBAR_GUTTER = key("scrollbar-gutter", ScrollbarGutter.class);

    // scrolling
    /** Whether an unused wheel scroll passes to the enclosing box. */
    public static final Key<Overscroll> OVERSCROLL_BEHAVIOR_X = key("overscroll-behavior-x", Overscroll.class);
    public static final Key<Overscroll> OVERSCROLL_BEHAVIOR_Y = key("overscroll-behavior-y", Overscroll.class);
    /** Whether scrolls jump or slide. */
    public static final Key<ScrollBehavior> SCROLL_BEHAVIOR = key("scroll-behavior", ScrollBehavior.class);
    /** Keeps visible content still when something above it resizes. */
    public static final Key<OverflowAnchor> OVERFLOW_ANCHOR = key("overflow-anchor", OverflowAnchor.class);

    // replaced content: a picture in a box that is not the shape the picture is
    /** How an image fits its box. */
    public static final Key<ObjectFit> OBJECT_FIT = key("object-fit", ObjectFit.class);
    /** Where an image sits in its box, as a share of the leftover room. */
    public static final Key<Length> OBJECT_POSITION_X = key("object-position-x", Length.class);
    public static final Key<Length> OBJECT_POSITION_Y = key("object-position-y", Length.class);

    // ring: the frame drawn around whatever has the keyboard
    /** Focus ring thickness (tailwind ring-*). */
    public static final Key<Integer> RING_WIDTH = key("ring-width", Integer.class);
    /** Focus ring colour. No ring is drawn at width zero. */
    public static final Key<Integer> RING_COLOR = key("ring-color", Integer.class);
    /** Gap between the box and its focus ring. */
    public static final Key<Integer> RING_OFFSET = key("ring-offset", Integer.class);

    // shadow: the soft darkness laid behind a box
    /**
     * How far the box shadow spreads past the edges, in pixels (tailwind shadow-sm to shadow-2xl). Offset slightly down
     * and fading out; zero draws none.
     */
    public static final Key<Integer> BOX_SHADOW = key("box-shadow", Integer.class);
    /** Shadow colour at its darkest. Defaults to black at a third opacity. */
    public static final Key<Integer> SHADOW_COLOR = key("shadow-color", Integer.class);

    // text field: how the caret and the hint of an input or a textarea look
    /** Text field caret colour. Defaults to the text colour. */
    public static final Key<Integer> CARET_COLOR = key("caret-color", Integer.class);
    /** Placeholder colour. Defaults to the dimmed text colour. */
    public static final Key<Integer> PLACEHOLDER_COLOR = key("placeholder-color", Integer.class);
    /** Selected text highlight. Defaults to translucent blue. */
    public static final Key<Integer> SELECTION_COLOR = key("selection-color", Integer.class);

    // lists
    /** List item marker and whether it sits inside or outside the text. */
    public static final Key<ListStyle> LIST_STYLE_TYPE = key("list-style-type", ListStyle.class);
    public static final Key<ListStylePosition> LIST_STYLE_POSITION = key("list-style-position", ListStylePosition.class);

    // misc
    public static final Key<Visibility> VISIBILITY = key("visibility", Visibility.class);
    /** Light or dark, as read by the dark: variant. The nearest ancestor that sets it decides. */
    public static final Key<ColorScheme> COLOR_SCHEME = key("color-scheme", ColorScheme.class);
    public static final Key<Float> OPACITY = key("opacity", Float.class);

    // the shorthands that just hand the same value to all four sides
    public static final Key<?>[] MARGIN = { MARGIN_TOP, MARGIN_RIGHT, MARGIN_BOTTOM, MARGIN_LEFT };
    public static final Key<?>[] PADDING = { PADDING_TOP, PADDING_RIGHT, PADDING_BOTTOM, PADDING_LEFT };
    public static final Key<?>[] BORDER_WIDTH = { BORDER_TOP_WIDTH, BORDER_RIGHT_WIDTH, BORDER_BOTTOM_WIDTH, BORDER_LEFT_WIDTH };
    public static final Key<?>[] BORDER_COLOR = { BORDER_TOP_COLOR, BORDER_RIGHT_COLOR, BORDER_BOTTOM_COLOR, BORDER_LEFT_COLOR };
    public static final Key<?>[] BORDER_STYLE = { BORDER_TOP_STYLE, BORDER_RIGHT_STYLE, BORDER_BOTTOM_STYLE, BORDER_LEFT_STYLE };
    public static final Key<?>[] INSET = { TOP, RIGHT, BOTTOM, LEFT };
    public static final Key<?>[] OVERFLOW = { OVERFLOW_X, OVERFLOW_Y };
    public static final Key<?>[] GAP = { ROW_GAP, COLUMN_GAP };
    public static final Key<?>[] OVERSCROLL_BEHAVIOR = { OVERSCROLL_BEHAVIOR_X, OVERSCROLL_BEHAVIOR_Y };

    /** Keys that inherit down the tree, as in css. */
    public static final Key<?>[] INHERITED = {
            COLOR, TEXT_GRADIENT, FONT_SIZE, BOLD, ITALIC, UNDERLINE, STRIKETHROUGH, TEXT_SHADOW,
            TEXT_ALIGN, LINE_HEIGHT, LETTER_SPACING, WHITE_SPACE, VISIBILITY,
            // how the bars look comes down the tree the way css inherits scrollbar-width and scrollbar-color,
            // so one class on the root dresses every scroll container under it. Where they sit does not.
            SCROLLBAR_HIDDEN, SCROLLBAR_WIDTH, SCROLLBAR_THUMB_COLOR, SCROLLBAR_TRACK_COLOR, SCROLLBAR_RADIUS,
            WORD_BREAK, BORDER_COLLAPSE, CAPTION_SIDE,
            // a list says once what its items are marked with, the way css inherits both of these
            LIST_STYLE_TYPE, LIST_STYLE_POSITION,
            // one scheme on the root puts everything under it into dark:, the way css inherits it
            COLOR_SCHEME
    };

    /** A style with nothing set. */
    public static final ElementStyle UNSET = new ElementStyle(new Object[KEYS.size()]);

    public enum Display {
        BLOCK, INLINE, INLINE_BLOCK, FLEX, GRID, LIST_ITEM,
        TABLE, TABLE_ROW_GROUP, TABLE_HEADER_GROUP, TABLE_FOOTER_GROUP, TABLE_ROW, TABLE_CELL, TABLE_CAPTION,
        NONE
    }
    /** Whether table columns are sized from content or split evenly. */
    public enum TableLayout { AUTO, FIXED }
    /** Whether adjacent cell borders overlap or each keep their own room. */
    public enum BorderCollapse { SEPARATE, COLLAPSE }
    /** How a border side is drawn. DOUBLE is two lines with a gap, each a third of the width; NONE zeroes the width. */
    public enum BorderStyle { SOLID, DASHED, DOTTED, DOUBLE, NONE }
    public enum CaptionSide { TOP, BOTTOM }
    /** Which side a box floats to. */
    public enum Floating { NONE, LEFT, RIGHT }
    /** Which floats a box must start below. */
    public enum Clear { NONE, LEFT, RIGHT, BOTH }
    /** Direction a grid auto-places items. */
    public enum GridFlow { ROW, COLUMN }

    /** The tracks of one grid axis, in order. */
    public record Tracks(java.util.List<net.tutla.craftytml.client.ctml.style.Track> items) {
        public static final Tracks NONE = new Tracks(java.util.List.of());
        public int size(){ return items.size(); }
        @Override public String toString(){ return items.isEmpty() ? "none" : items.toString(); }
    }
    public enum Position { STATIC, RELATIVE, ABSOLUTE, FIXED, STICKY }
    public enum BoxSizing { CONTENT_BOX, BORDER_BOX }
    public enum TextAlign { LEFT, CENTER, RIGHT }
    public enum WhiteSpace { NORMAL, NOWRAP, PRE }
    public enum TextOverflow { CLIP, ELLIPSIS }
    /**
     * Where lines may break. NORMAL: at spaces and between CJK characters. BREAK_WORD: also inside words too long for
     * the line. BREAK_ALL: anywhere. KEEP_ALL: only at spaces.
     */
    public enum WordBreak { NORMAL, BREAK_WORD, BREAK_ALL, KEEP_ALL }
    public enum FlexDirection { ROW, ROW_REVERSE, COLUMN, COLUMN_REVERSE }
    public enum FlexWrap { NOWRAP, WRAP, WRAP_REVERSE }
    public enum JustifyContent { START, CENTER, END, SPACE_BETWEEN, SPACE_AROUND, SPACE_EVENLY }
    public enum AlignItems { START, CENTER, END, STRETCH, BASELINE }
    /** How multiple flex lines are spread on the cross axis. */
    public enum AlignContent { START, CENTER, END, SPACE_BETWEEN, SPACE_AROUND, SPACE_EVENLY, STRETCH }
    /** Where an inline item sits on its line. */
    public enum VerticalAlign { BASELINE, TOP, MIDDLE, BOTTOM, TEXT_TOP, TEXT_BOTTOM, SUB, SUPER }
    /**
     * VISIBLE spills; CLIP cuts off; HIDDEN cuts off but scrolls from code; SCROLL always shows a bar; AUTO shows one
     * when needed.
     */
    public enum Overflow { VISIBLE, HIDDEN, CLIP, SCROLL, AUTO }
    /**
     * AUTO reserves no room; STABLE reserves the far edge whenever the axis can scroll; BOTH_EDGES reserves both edges.
     */
    public enum ScrollbarGutter { AUTO, STABLE, BOTH_EDGES }
    /** AUTO passes unused wheel scroll outward; CONTAIN and NONE keep it. */
    public enum Overscroll { AUTO, CONTAIN, NONE }
    /** AUTO jumps. SMOOTH slides script and ui requested scrolls. GLIDE also slides wheel and key scrolls. */
    public enum ScrollBehavior { AUTO, SMOOTH, GLIDE }
    /** AUTO keeps visible content still when something above resizes; NONE doesn't. */
    public enum OverflowAnchor { AUTO, NONE }
    /** Where a background stops. TEXT clips it to the glyphs. */
    public enum BackgroundClip { BORDER_BOX, PADDING_BOX, CONTENT_BOX, TEXT }
    public enum Visibility { VISIBLE, HIDDEN }
    /** Whether colours under an element are light or dark. */
    public enum ColorScheme { LIGHT, DARK }

    /**
     * FILL stretches; CONTAIN fits whole; COVER fills and crops; NONE keeps the natural size; SCALE_DOWN is the smaller
     * of NONE and CONTAIN.
     */
    public enum ObjectFit { FILL, CONTAIN, COVER, NONE, SCALE_DOWN }

    /** List markers: the first three are shapes; the rest are counters (1. a. A. i. I.). */
    public enum ListStyle {
        NONE, DISC, CIRCLE, SQUARE,
        DECIMAL, DECIMAL_LEADING_ZERO, LOWER_ALPHA, UPPER_ALPHA, LOWER_ROMAN, UPPER_ROMAN
    }

    /** Whether the marker sits outside the content or inside it. */
    public enum ListStylePosition { OUTSIDE, INSIDE }

    private final Object[] values;
    private int hash; // worked out once: these get used as map keys and nothing ever changes underneath

    private ElementStyle(Object[] values){ this.values = values; }

    private static <T> Key<T> key(String cssName, Class<T> type){
        Key<T> key = new Key<>(cssName, type, KEYS.size());
        KEYS.add(key);
        KEYS_BY_NAME.put(cssName, key);
        return key;
    }

    public static List<Key<?>> keys(){
        return Collections.unmodifiableList(KEYS);
    }

    public static Key<?> keyFromName(String cssName){
        return KEYS_BY_NAME.get(cssName);
    }

    public static Builder builder(){
        return new Builder(new Object[KEYS.size()]);
    }

    public Builder toBuilder(){
        return new Builder(values.clone());
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Key<T> key){
        return (T) values[key.index];
    }

    public <T> T get(Key<T> key, T fallback){
        T value = get(key);
        return value == null ? fallback : value;
    }

    public int get(Key<Integer> key, int fallback){
        Integer value = get(key);
        return value == null ? fallback : value;
    }

    public boolean get(Key<Boolean> key, boolean fallback){
        Boolean value = get(key);
        return value == null ? fallback : value;
    }

    public float get(Key<Float> key, float fallback){
        Float value = get(key);
        return value == null ? fallback : value;
    }

    public boolean isSet(Key<?> key){
        return values[key.index] != null;
    }

    public <T> ElementStyle with(Key<T> key, T value){
        return toBuilder().set(key, value).build();
    }

    @SafeVarargs
    public final int sum(Key<Integer>... keys){
        int total = 0;
        for (Key<Integer> key : keys) total += get(key, 0);
        return total;
    }

    public int horizontalBorder(){ return sum(BORDER_LEFT_WIDTH, BORDER_RIGHT_WIDTH); }
    public int verticalBorder(){ return sum(BORDER_TOP_WIDTH, BORDER_BOTTOM_WIDTH); }

    /** A length key in pixels, against the given basis. */
    public int resolve(Key<Length> key, int basis, int viewWidth, int viewHeight, int fallback){
        return Length.resolve(get(key), basis, viewWidth, viewHeight, fallback);
    }

    /** This style, falling back to the other for anything unset. */
    public ElementStyle inherit(ElementStyle parent){
        if (parent == null) return this;
        Object[] merged = values.clone();
        for (int i = 0; i < merged.length; i++) if (merged[i] == null) merged[i] = parent.values[i];
        return new ElementStyle(merged);
    }

    /** This style plus the parent's inherited keys. */
    public ElementStyle inheritFrom(ElementStyle parent){
        if (parent == null) return this;
        Object[] merged = values.clone();
        for (Key<?> key : INHERITED) if (merged[key.index] == null) merged[key.index] = parent.values[key.index];
        return new ElementStyle(merged);
    }

    public Map<String, Object> getAssignedStyles(){
        Map<String, Object> assigned = new LinkedHashMap<>();
        for (Key<?> key : KEYS) if (values[key.index] != null) assigned.put(key.cssName, values[key.index]);
        return assigned;
    }

    @Override
    public boolean equals(Object other){
        return other instanceof ElementStyle style && Arrays.equals(values, style.values);
    }

    @Override
    public int hashCode(){
        if (hash == 0) hash = Arrays.hashCode(values);
        return hash;
    }

    @Override
    public String toString(){
        return "ElementStyle" + getAssignedStyles();
    }

    public static final class Key<T> {
        public final String cssName;
        public final Class<T> type;
        final int index;

        private Key(String cssName, Class<T> type, int index){
            this.cssName = cssName;
            this.type = type;
            this.index = index;
        }

        @Override
        public String toString(){ return cssName; }
    }

    public static final class Builder {
        private final Object[] values;

        private Builder(Object[] values){ this.values = values; }

        /** The builder's current values. */
        @SuppressWarnings("unchecked")
        public <T> T get(Key<T> key){
            return (T) values[key.index];
        }

        public <T> T get(Key<T> key, T fallback){
            T value = get(key);
            return value == null ? fallback : value;
        }

        /** Copies every set value from the other style; its unset slots are skipped. */
        public Builder setAll(ElementStyle style){
            for (int i = 0; i < values.length; i++) if (style.values[i] != null) values[i] = style.values[i];
            return this;
        }

        public <T> Builder set(Key<T> key, T value){
            values[key.index] = value;
            return this;
        }

        /** Sets one value on every key of a shorthand. */
        public <T> Builder set(Key<?>[] shorthand, T value){
            for (Key<?> key : shorthand) values[key.index] = key.type.cast(value);
            return this;
        }

        public Builder set(String cssName, Object value){
            Key<?> key = KEYS_BY_NAME.get(cssName);
            if (key == null) throw new IllegalArgumentException("Unknown style: " + cssName);
            values[key.index] = key.type.cast(value);
            return this;
        }

        public ElementStyle build(){
            return new ElementStyle(values.clone());
        }
    }
}
