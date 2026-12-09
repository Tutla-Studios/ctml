package net.tutla.craftytml.client.ctml;

import net.tutla.craftytml.client.ctml.property.Callback;
import net.tutla.craftytml.client.ctml.property.ClassName;
import net.tutla.craftytml.client.ctml.property.Draggable;
import net.tutla.craftytml.client.ctml.property.ID;
import net.tutla.craftytml.client.ctml.property.ScrollInto;
import net.tutla.craftytml.client.ctml.property.ScrollX;
import net.tutla.craftytml.client.ctml.property.ScrollY;
import net.tutla.craftytml.client.ctml.property.TabIndex;
import net.tutla.craftytml.client.ctml.style.Media;
import net.tutla.craftytml.client.ctml.style.TailwindParser;
import net.tutla.craftytml.client.ctml.style.Variant;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.dom.DOMTreeNode;
import net.tutla.craftytml.client.tusan.CTMLTokenType;
import net.tutla.tums.tusan.TusanContext;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * One kind of element: its tag, accepted properties, whether it holds children, and its default style. One instance per
 * kind is registered in {@link net.tutla.craftytml.client.tusan.register.ElementRegistry}; the parser makes a fresh one
 * per element.
 *
 * <p>Style is layered: plain classes, then variant classes that currently hold, then styles set by hand. Setting the
 * class property again replaces everything the old classes set.
 *
 * <p>To add an element, subclass with its tag and override {@link #defaultStyle} if it differs from a div.
 */
public abstract class CTMLElement implements Variant.State {
    public final String name;
    public final CTMLElementProperties propertyList; //wierd naming convention cuz properties would eb for an instance not like the shi itself iywim
    private ElementStyle style = ElementStyle.UNSET; //not final like the property list cuz every style set swaps the whole thing out
    private ElementStyle classStyle = ElementStyle.UNSET; //what the class property last read as, under the styles set by hand
    private List<TailwindParser.Layer> classLayers = List.of(); //and the ones behind a variant, in the order written
    private long usedVariants; //every variant those layers name, so a state nothing asks about costs nothing
    private ElementStyle computed; //style over the element's defaults, kept until something changes it
    private long computedFor; //the variants that were holding when that was worked out

    //what the variants about this element itself ask: see Variant
    private boolean hovered;
    private boolean focused;
    private boolean focusWithin;
    private boolean active;

    //every id in play, so one made up here can never land on one a script wrote
    private static final Set<String> TAKEN_IDS = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger MINTED = new AtomicInteger();

    private DOMTreeNode node; //the dom node this element sits in, for marking a change on up the tree
    private DOMContext context; //the context its strings read their ${variables} out of, once it is in one

    private int dragX = 0; //how far the user has dragged this element from where layout put it
    private int dragY = 0;

    private int scrollX = 0; //how far the content inside this element has been scrolled away from its start
    private int scrollY = 0;

    private int scrollTargetX = 0; //where the content is heading, which is where it already is unless it is sliding
    private int scrollTargetY = 0;

    //how far along the room it had the scroll sits, so the same place comes back after a resize
    private float scrollShareX = -1;
    private float scrollShareY = -1;
    private long scrollView = 0; //the viewport the pixels above were measured in

    private DOMTreeElement scrollAnchor; //the box the scroll is held against while something above it resizes
    private int scrollAnchorX; //and where in the scrollport that box was showing, on each axis
    private int scrollAnchorY;

    private String scrollInto; //an id a script asked to be brought into view, until whatever lays out takes it

    //where the drag sits as a share of the room it had, so the same spot comes back after a resize
    private float dragShareX = -1;
    private float dragShareY = -1;
    public final Boolean hasChildren;

    public final CTMLTokenType tokenType;
    public final CTMLTokenType closingTokenType;

    public CTMLElement(String name, CTMLElementProperties propertyList, Boolean hasChildren, CTMLTokenType tokenType, CTMLTokenType closingTokenType){
        this.name = name;
        this.propertyList = propertyList;
        this.hasChildren = hasChildren;
        this.tokenType = tokenType;
        this.closingTokenType = closingTokenType;
    }

    /* public void makeFirstNode(){
        isFirstNode = true;
    }

    public Boolean isFirstNode(){
        return isFirstNode;
    }
     */

    public void updateProperty(String name, Object value, TusanContext ctx){
        propertyList.updateProperty(name, value, ctx);
        computed = null; // an element whose defaults depend on a property, an input's type, has to ask again
        changed();

        ElementProperty property = propertyList.propertyFromName(name);
        if (property instanceof ID id && id.hasValue()) TAKEN_IDS.add(id.getStringValue());
        if (property instanceof ClassName classes && classes.hasValue()){
            // the ctx is what lets a bad class point at itself, and the classes are read as the
            // screen shows them: a ${variable} in the list names a class like anything else does
            applyClassStyles(resolve(classes.getStringValue()), ctx);
        }
        // the three a script sets to scroll the element, which is the only lever a script has
        if (property instanceof ScrollX x && x.hasValue()) scrollFromScript(x.getPixels(), scrollTargetY);
        if (property instanceof ScrollY y && y.hasValue()) scrollFromScript(scrollTargetX, y.getPixels());
        if (property instanceof ScrollInto into && into.hasValue()) scrollInto = into.getStringValue();
    }

    /**
     * Initial values of the non-inherited styles. Inherited ones must not go here or they would block the parent's
     * value.
     */
    public static final ElementStyle DEFAULTS = ElementStyle.builder()
            .set(ElementStyle.DISPLAY, ElementStyle.Display.BLOCK)
            .set(ElementStyle.POSITION, ElementStyle.Position.STATIC)
            .set(ElementStyle.BOX_SIZING, ElementStyle.BoxSizing.BORDER_BOX) // what tailwind's preflight does
            .build();

    /** Initial values of the inherited styles, seeded once at the layout root rather than on each element. */
    public static final ElementStyle INHERITED_INITIAL = ElementStyle.builder()
            .set(ElementStyle.COLOR, 0xFFFFFFFF)
            .set(ElementStyle.FONT_SIZE, 16)
            .set(ElementStyle.TEXT_ALIGN, ElementStyle.TextAlign.LEFT)
            .set(ElementStyle.TEXT_SHADOW, true) // minecraft draws text with a shadow unless told not to
            .set(ElementStyle.WHITE_SPACE, ElementStyle.WhiteSpace.NORMAL)
            .set(ElementStyle.VISIBILITY, ElementStyle.Visibility.VISIBLE)
            .build();

    /** The element's starting style; override where it differs from a div. */
    public ElementStyle defaultStyle(){
        return DEFAULTS;
    }

    public void applyClassStyles(String classList){
        applyClassStyles(classList, null);
    }

    /** The class list minus classes still containing an unfilled ${variable}, so those aren't warned about. */
    private static String named(String classList){
        if (!DOMContext.hasVariables(classList)) return classList;

        StringBuilder kept = new StringBuilder();
        for (String each : classList.strip().split("\\s+")) {
            if (each.isEmpty() || each.contains("${")) continue;
            if (!kept.isEmpty()) kept.append(' ');
            kept.append(each);
        }
        return kept.toString();
    }

    /** Applies a class list, warning about each unknown class or unusable value instead of failing. */
    public void applyClassStyles(String classList, TusanContext ctx){
        TailwindParser.Sheet sheet = TailwindParser.read(named(classList));

        for (TailwindParser.Problem problem : sheet.problems()) {
            String message = switch (problem.reason()) {
                case UNKNOWN -> "<" + name + "> has the class \"" + problem.className()
                        + "\", which nothing knows how to style";
                case BAD_VALUE -> "<" + name + "> has the class \"" + problem.className()
                        + "\", whose value is not one " + (problem.key() == null ? "it" : problem.key())
                        + " can take";
            };
            CTMLDiagnostics.warn(problem.reason() == TailwindParser.Problem.Reason.UNKNOWN
                    ? "UnknownClass"
                    : "UnusableValue", message, ctx);
        }

        // the class property says everything the classes have to say, so reading it again replaces what
        // it said before rather than piling onto it: a script that takes "hidden" off the list means it
        // to go. Styles set by hand are a layer of their own and sit on top of this, the way css has them
        classStyle = sheet.base();
        classLayers = sheet.layers();
        usedVariants = 0;
        for (TailwindParser.Layer layer : classLayers) usedVariants |= layer.mask();
        computed = null;
        changed();
    }

    /** The element's own styles over its defaults. */
    public ElementStyle getStyle(){
        long holding = holdingVariants();
        if (computed == null || holding != computedFor) {
            computed = getOwnStyle(holding).inherit(defaultStyle());
            computedFor = holding;
        }
        return computed;
    }

    /** Only the styles actually set on this element, without defaults. */
    public ElementStyle getOwnStyle(){
        return getOwnStyle(holdingVariants());
    }

    /** Merges the style layers: plain classes, then holding variant classes in written order, then hand-set styles. */
    private ElementStyle getOwnStyle(long holding){
        ElementStyle layered = classStyle;
        if (holding != 0) {
            for (TailwindParser.Layer layer : classLayers) {
                if ((layer.mask() & ~holding) == 0) layered = layer.style().inherit(layered);
            }
        }
        return style.inherit(layered);
    }

    /** Bitmask of the variants this element's classes use that currently hold. */
    private long holdingVariants(){
        if (usedVariants == 0) return 0;

        long holding = 0;
        for (Variant variant : Variant.values()) {
            long bit = 1L << variant.ordinal();
            if ((usedVariants & bit) != 0 && variant.holds(this)) holding |= bit;
        }
        return holding;
    }

    /**
     * Sets hover (cursor over it or a descendant). Returns whether a class depends on it, i.e. whether a relayout is
     * needed.
     */
    public boolean setHovered(boolean hovered){
        if (this.hovered == hovered) return false;
        this.hovered = hovered;
        return restyled(Variant.HOVER);
    }

    /** Sets whether the element has keyboard focus, for focus: and focus-visible:. */
    public boolean setFocused(boolean focused){
        if (this.focused == focused) return false;
        this.focused = focused;
        return restyled(Variant.FOCUS, Variant.FOCUS_VISIBLE, Variant.FOCUS_WITHIN);
    }

    /** Sets whether a descendant has focus, for focus-within:. */
    public boolean setFocusWithin(boolean focusWithin){
        if (this.focusWithin == focusWithin) return false;
        this.focusWithin = focusWithin;
        return restyled(Variant.FOCUS_WITHIN);
    }

    /** Sets whether a mouse button is held on it or a descendant, for active:. */
    public boolean setActive(boolean active){
        if (this.active == active) return false;
        this.active = active;
        return restyled(Variant.ACTIVE);
    }

    /** Marks the element changed if any of its classes use one of these variants, and returns whether it did. */
    private boolean restyled(Variant... variants){
        for (Variant variant : variants) {
            if ((usedVariants & (1L << variant.ordinal())) == 0) continue;
            computed = null;
            changed();
            return true;
        }
        return false;
    }

    @Override public boolean isHovered(){ return hovered; }
    @Override public boolean isFocused(){ return focused; }
    @Override public boolean isFocusWithin(){ return focusWithin; }
    @Override public boolean isActive(){ return active; }

    /**
     * Whether the element is dark: the color scheme of the nearest ancestor-or-self that sets one, else the host's.
     * Reads styles directly since getStyle depends on this.
     */
    @Override
    public boolean isDark(){
        for (CTMLElement each = this; each != null; each = each.parentElement()) {
            ElementStyle.ColorScheme scheme = each.style.get(ElementStyle.COLOR_SCHEME);
            if (scheme == null) scheme = each.classStyle.get(ElementStyle.COLOR_SCHEME);
            if (scheme != null) return scheme == ElementStyle.ColorScheme.DARK;
        }
        return Media.isDark();
    }

    @Override
    public int siblingIndex(){
        DOMTreeElement parent = node == null ? null : node.getParent();
        if (parent == null) return -1;

        int index = 0;
        for (DOMTreeNode sibling : parent.getChildren()) {
            if (sibling == node) return index;
            if (sibling instanceof DOMTreeElement) index++;
        }
        return -1;
    }

    @Override
    public int siblingCount(){
        DOMTreeElement parent = node == null ? null : node.getParent();
        if (parent == null) return 0;

        int count = 0;
        for (DOMTreeNode sibling : parent.getChildren()) if (sibling instanceof DOMTreeElement) count++;
        return count;
    }

    private CTMLElement parentElement(){
        DOMTreeElement parent = node == null ? null : node.getParent();
        return parent == null ? null : parent.getElement();
    }

    public void setStyle(ElementStyle style){
        this.style = style == null ? ElementStyle.UNSET : style;
        computed = null;
        changed();
    }

    public <T> void updateStyle(ElementStyle.Key<T> key, T value){
        setStyle(style.with(key, value));
    }

    public void updateStyle(String cssName, Object value){
        setStyle(style.toBuilder().set(cssName, value).build());
    }

    /** The tab order position, or TabIndex.UNSET. An unset element is still focusable if it scrolls. */
    public int getTabIndex(){
        int index = propertyList.propertyFromName("tabindex") instanceof TabIndex tabindex
                ? tabindex.getIndex()
                : TabIndex.UNSET;
        return index == TabIndex.UNSET ? defaultTabIndex() : index;
    }

    /** Tab index when none is set: unfocusable, except for buttons. */
    public int defaultTabIndex(){
        return TabIndex.UNSET;
    }

    /**
     * The text the element shows, with ${variables} filled in. Form controls override this with their value or
     * placeholder.
     */
    public String shownText(){
        return getStringProperty("text");
    }

    /** The tree element wrapping this one, or null. */
    protected DOMTreeElement domElement(){
        return node instanceof DOMTreeElement element ? element : null;
    }

    /** Whether a press fires INPUT instead of a plain click. */
    public boolean firesInput(){
        return false;
    }

    /**
     * The element's id, or a generated one on first call. Generated ids never collide with ids written in the script.
     */
    public String getId(){
        if (propertyList.propertyFromName("id") instanceof ID id) {
            if (id.hasValue()) return id.getStringValue();
            String made = mint(name);
            propertyList.updateProperty("id", made, null); // not through updateProperty: an id moves nothing
            return made;
        }
        return null;
    }

    private static String mint(String tag){
        String made;
        do {
            made = tag + "-" + MINTED.incrementAndGet();
        } while (!TAKEN_IDS.add(made));
        return made;
    }

    /** The callback name, or null. */
    public String getCallback(){
        return propertyList.propertyFromName("callback") instanceof Callback callback && callback.hasValue()
                ? resolve(callback.getStringValue())
                : null;
    }

    public boolean isDraggable(){
        return propertyList.propertyFromName("draggable") instanceof Draggable draggable && draggable.isOn();
    }

    public int getDragX(){ return dragX; }
    public int getDragY(){ return dragY; }

    /** Offset from the element's layout position from dragging. */
    /** Sets the drag offset in pixels and clears the remembered share; layout recomputes the share. */
    public void setDragOffset(int dragX, int dragY){
        dragShareX = -1;
        dragShareY = -1;
        if (dragX == this.dragX && dragY == this.dragY) return; // layout clamps these every frame, so most calls change nothing
        this.dragX = dragX;
        this.dragY = dragY;
        changed();
    }

    /**
     * Sets the drag position as a share (0 to 1) of the available room, so it survives resizes and gui scale changes.
     * Below zero means none.
     */
    public void setDragShare(float shareX, float shareY){
        dragShareX = shareX < 0 ? -1 : Math.clamp(shareX, 0.0f, 1.0f);
        dragShareY = shareY < 0 ? -1 : Math.clamp(shareY, 0.0f, 1.0f);
    }

    public float getDragShareX(){ return dragShareX; }
    public float getDragShareY(){ return dragShareY; }

    /** Whether the element has been dragged, even to a share of zero. */
    public boolean isDragged(){
        return dragX != 0 || dragY != 0 || dragShareX >= 0 || dragShareY >= 0;
    }

    /** Binds the dom node built around this element. */
    public void bind(DOMTreeNode node){
        this.node = node;
    }

    /** Sets the context whose variables ${...} resolves against. Without one, strings are used as written. */
    public void setContext(DOMContext context){
        this.context = context;
    }

    public DOMContext getContext(){
        return context;
    }

    /** The string with every ${variable} filled in. */
    public String resolve(String raw){
        return context == null ? raw : context.resolve(raw);
    }

    /**
     * A string property with ${variables} filled in, or null if unset. The id is never resolved, since elements are
     * looked up by it.
     */
    public String getStringProperty(String name){
        ElementProperty property = propertyList.propertyFromName(name);
        if (property == null || !property.hasValue()) return null;
        return resolve(String.valueOf(property.getValue()));
    }

    /** Called when a variable changes: re-resolves properties and re-parses the class list. */
    public void rereadVariables(){
        boolean moved = false;
        for (ElementProperty property : propertyList.getAssignedProperties().values()) {
            if (property.name.equals("id")) continue; // an id is never interpolated, so it never moves
            if (!(property.getValue() instanceof String written) || !DOMContext.hasVariables(written)) continue;

            if (property instanceof ClassName) applyClassStyles(resolve(written), null);
            moved = true;
        }
        if (moved) changed();
    }

    /** Marks this element's layout, and its ancestors', as out of date. */
    protected void changed(){
        if (node == null) DOMTreeNode.touch();
        else node.touched();
    }

    public int getScrollX(){ return scrollX; }
    public int getScrollY(){ return scrollY; }

    /** Scroll offset of the content in gui pixels. Setting it jumps there and clears the remembered share. */
    /** A script-requested scroll; slides if scroll-behavior says so. */
    public void scrollFromScript(int scrollX, int scrollY){
        if (getStyle().get(ElementStyle.SCROLL_BEHAVIOR, ElementStyle.ScrollBehavior.AUTO)
                == ElementStyle.ScrollBehavior.AUTO) {
            setScrollOffset(scrollX, scrollY);
        } else {
            slideScrollTo(scrollX, scrollY);
        }
    }

    public void setScrollOffset(int scrollX, int scrollY){
        scrollShareX = -1;
        scrollShareY = -1;
        scrollAnchor = null; // the user is looking somewhere else now, so the old anchor means nothing
        scrollTargetX = scrollX;
        scrollTargetY = scrollY;
        if (scrollX == this.scrollX && scrollY == this.scrollY) return;
        this.scrollX = scrollX;
        this.scrollY = scrollY;
        changed();
    }

    /** Like setScroll, but slides there over the next few frames. */
    public void slideScrollTo(int scrollX, int scrollY){
        scrollShareX = -1;
        scrollShareY = -1;
        scrollAnchor = null;
        if (scrollX == scrollTargetX && scrollY == scrollTargetY) return;
        scrollTargetX = scrollX;
        scrollTargetY = scrollY;
        changed();
    }

    public int getScrollTargetX(){ return scrollTargetX; }
    public int getScrollTargetY(){ return scrollTargetY; }

    /** Whether a scroll slide is still in progress. */
    public boolean isSliding(){
        return scrollX != scrollTargetX || scrollY != scrollTargetY;
    }

    /** Advances a slide by an ease-out step of at least one pixel. Returns whether it is still sliding. */
    public boolean advanceScroll(float seconds, float tau){
        if (!isSliding()) return false;
        float keep = (float) Math.exp(-seconds / Math.max(0.001f, tau));
        int x = step(scrollX, scrollTargetX, keep);
        int y = step(scrollY, scrollTargetY, keep);
        if (x == scrollX && y == scrollY) return false;
        scrollX = x;
        scrollY = y;
        changed();
        return true;
    }

    private static int step(int from, int to, float keep){
        if (from == to) return from;
        int moved = Math.round(to + (from - to) * keep);
        if (moved == from) moved = from + (to > from ? 1 : -1);
        return to > from ? Math.min(moved, to) : Math.max(moved, to);
    }

    /**
     * The scroll offset to lay out with. If the viewport size changed since the offset was set, uses the remembered
     * share instead so resizes keep the same view.
     */
    public int scrollFor(boolean vertical, int max, long view){
        float share = vertical ? scrollShareY : scrollShareX;
        if (view != scrollView && share >= 0) return Math.round(share * max);
        return Math.clamp(vertical ? scrollY : scrollX, 0, max);
    }

    /** Called by layout with the final scroll offset and its maximums. */
    public void settleScroll(int scrollX, int scrollY, int maxX, int maxY, long view){
        scrollView = view;
        if (maxX > 0) scrollShareX = scrollX / (float) maxX;
        if (maxY > 0) scrollShareY = scrollY / (float) maxY;
        scrollTargetX = Math.clamp(scrollTargetX, 0, maxX);
        scrollTargetY = Math.clamp(scrollTargetY, 0, maxY);
        if (scrollX == this.scrollX && scrollY == this.scrollY) return;
        this.scrollX = scrollX;
        this.scrollY = scrollY;
        changed();
    }

    /** Scroll position as a share (0 to 1) of the scrollable range, or below zero if none. */
    public float getScrollShareX(){ return scrollShareX; }
    public float getScrollShareY(){ return scrollShareY; }

    public void setScrollShare(float shareX, float shareY){
        scrollShareX = shareX < 0 ? -1 : Math.clamp(shareX, 0.0f, 1.0f);
        scrollShareY = shareY < 0 ? -1 : Math.clamp(shareY, 0.0f, 1.0f);
        scrollView = 0; // nothing has been measured yet, so the share is what gets believed
    }

    /** The child the scroll is anchored to, and its position when picked. */
    public DOMTreeElement getScrollAnchor(){ return scrollAnchor; }
    public int getScrollAnchorX(){ return scrollAnchorX; }
    public int getScrollAnchorY(){ return scrollAnchorY; }

    /** Sets the scroll anchor and its position in the scrollport. */
    public void setScrollAnchor(DOMTreeElement anchor, int x, int y){
        scrollAnchor = anchor;
        scrollAnchorX = x;
        scrollAnchorY = y;
    }

    /** Returns and clears the id a script asked to scroll into view. */
    public String takeScrollInto(){
        String id = scrollInto;
        scrollInto = null;
        return resolve(id);
    }

    public CTMLElement newInstance(){
        try {
            return getClass().getDeclaredConstructor().newInstance();
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    public DOMTreeElement newNode(){
        return new DOMTreeElement(newInstance());
    }
}
