package net.tutla.craftytml.client.dom;


import net.tutla.craftytml.client.ctml.CTMLElement;
import net.tutla.craftytml.client.ctml.ElementProperty;
import net.tutla.craftytml.client.ctml.ElementStyle;
import net.tutla.tums.tusan.TusanContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A tree element: its {@link net.tutla.craftytml.client.ctml.CTMLElement}, properties, styles and children.
 *
 * <p>Callbacks receive these and {@link DOMContext#getElementById} returns them. Setting a property or style marks the
 * tree changed, so it is relaid out next frame.
 */
public class DOMTreeElement extends DOMTreeNode {
    private final CTMLElement element;
    final List<DOMTreeNode> children = new ArrayList<>();

    public DOMTreeElement(CTMLElement element) {
        this.element = element;
        element.bind(this); // so a style set on the element marks the tree above it as changed
    }

    public CTMLElement getElement() { return element; }

    public String getTag() { return element.name; }

    public DOMTreeElement property(String name, Object value, TusanContext ctx) {
        element.updateProperty(name, value, ctx);
        return this;
    }

    public ElementProperty getProperty(String name) {
        return element.propertyList.propertyFromName(name);
    }

    public Object getPropertyValue(String name) {
        ElementProperty property = getProperty(name);
        return property == null ? null : property.getValue();
    }

    public <T> DOMTreeElement style(ElementStyle.Key<T> key, T value) {
        element.updateStyle(key, value);
        return this;
    }

    public DOMTreeElement style(String cssName, Object value) {
        element.updateStyle(cssName, value);
        return this;
    }

    public ElementStyle getStyle() {
        return element.getStyle();
    }

    public boolean isDraggable() {
        return element.isDraggable();
    }

    public int getDragX() { return element.getDragX(); }

    public int getDragY() { return element.getDragY(); }

    public void setDragOffset(int dragX, int dragY) {
        element.setDragOffset(dragX, dragY);
    }

    public void setDragShare(float shareX, float shareY) {
        element.setDragShare(shareX, shareY);
    }

    public float getDragShareX() { return element.getDragShareX(); }

    public float getDragShareY() { return element.getDragShareY(); }

    public boolean isDragged() { return element.isDragged(); }

    public int getScrollX() { return element.getScrollX(); }

    public int getScrollY() { return element.getScrollY(); }

    public void setScrollOffset(int scrollX, int scrollY) {
        element.setScrollOffset(scrollX, scrollY);
    }

    /** Like setScroll, but slides over the next few frames. */
    public void slideScrollTo(int scrollX, int scrollY) {
        element.slideScrollTo(scrollX, scrollY);
    }

    public int getScrollTargetX() { return element.getScrollTargetX(); }

    public int getScrollTargetY() { return element.getScrollTargetY(); }

    public boolean isSliding() { return element.isSliding(); }

    public boolean advanceScroll(float seconds, float tau) {
        return element.advanceScroll(seconds, tau);
    }

    /** The scroll offset layout should use, given the viewport. */
    public int scrollFor(boolean vertical, int max, long view) {
        return element.scrollFor(vertical, max, view);
    }

    public void settleScroll(int scrollX, int scrollY, int maxX, int maxY, long view) {
        element.settleScroll(scrollX, scrollY, maxX, maxY, view);
    }

    public float getScrollShareX() { return element.getScrollShareX(); }

    public float getScrollShareY() { return element.getScrollShareY(); }

    public void setScrollShare(float shareX, float shareY) {
        element.setScrollShare(shareX, shareY);
    }

    public int getTabIndex() { return element.getTabIndex(); }

    /** The element's id, script-given or generated. */
    public String getId() { return element.getId(); }

    /** The callback name, or null. */
    public String getCallback() { return element.getCallback(); }

    /** Whether a press fires INPUT instead of a click (buttons do). */
    public boolean firesInput() { return element.firesInput(); }

    public DOMTreeElement getScrollAnchor() { return element.getScrollAnchor(); }

    public int getScrollAnchorX() { return element.getScrollAnchorX(); }

    public int getScrollAnchorY() { return element.getScrollAnchorY(); }

    public void setScrollAnchor(DOMTreeElement anchor, int x, int y) {
        element.setScrollAnchor(anchor, x, y);
    }

    public void scrollFromScript(int scrollX, int scrollY) {
        element.scrollFromScript(scrollX, scrollY);
    }

    /** Returns and clears the id a script asked to scroll into view. */
    public String takeScrollInto() { return element.takeScrollInto(); }

    public <T> T getStyleValue(ElementStyle.Key<T> key) {
        return element.getStyle().get(key);
    }

    /** Own styles with inherited ones filled in from ancestors. */
    public ElementStyle getResolvedStyle() {
        ElementStyle resolved = element.getStyle();
        for (DOMTreeElement ancestor = parent; ancestor != null; ancestor = ancestor.parent) {
            resolved = resolved.inheritFrom(ancestor.getStyle());
        }
        return resolved;
    }

    public DOMTreeElement append(DOMTreeNode child) {
        if (!element.hasChildren) throw new IllegalStateException("Element <" + getTag() + "> cannot hold children");
        child.detach();
        child.parent = this;
        children.add(child);
        // whatever is put in a tree reads its strings out of that tree's context, however late it arrives
        if (element.getContext() != null && child instanceof DOMTreeElement added) added.adopt(element.getContext());
        touched();
        return this;
    }

    /** Sets the context on this element and its descendants so their strings resolve. */
    public void adopt(DOMContext context) {
        walk(node -> {
            if (node instanceof DOMTreeElement each) each.getElement().setContext(context);
        });
    }

    public DOMContext getContext() { return element.getContext(); }

    /** The string with ${variables} filled in. */
    public String resolve(String raw) { return element.resolve(raw); }

    /** The element's shown text: its text, or a form control's value/placeholder. */
    public String shownText() { return element.shownText(); }

    /** A string property with variables resolved, or null. */
    public String getString(String name) { return element.getStringProperty(name); }

    /** Called when a variable changes, to re-resolve the element. */
    public void rereadVariables() { element.rereadVariables(); }

    public List<DOMTreeNode> getChildren() { return Collections.unmodifiableList(children); }

    /** The text property and direct text node children. */
    public List<DOMTreeText> getTextNodes() {
        List<DOMTreeText> result = new ArrayList<>();
        for (DOMTreeNode c : children) if (c instanceof DOMTreeText t) result.add(t);
        return result;
    }

    public List<DOMTreeElement> getChildElements() {
        List<DOMTreeElement> result = new ArrayList<>();
        for (DOMTreeNode c : children) if (c instanceof DOMTreeElement e) result.add(e);
        return result;
    }

    public List<DOMTreeElement> find(String tagName) {
        List<DOMTreeElement> result = new ArrayList<>();
        for (DOMTreeNode c : children) {
            if (c instanceof DOMTreeElement e) {
                if (e.getTag().equals(tagName)) result.add(e);
                result.addAll(e.find(tagName));
            }
        }
        return result;
    }

    public DOMTreeElement findFirst(String tagName) {
        for (DOMTreeNode c : children) {
            if (c instanceof DOMTreeElement e) {
                if (e.getTag().equals(tagName)) return e;
                DOMTreeElement nested = e.findFirst(tagName);
                if (nested != null) return nested;
            }
        }
        return null;
    }

    public List<DOMTreeElement> findByProperty(String name, Object value) {
        List<DOMTreeElement> result = new ArrayList<>();
        for (DOMTreeNode c : children) {
            if (c instanceof DOMTreeElement e) {
                Object held = e.getPropertyValue(name);
                if (held != null && held.equals(value)) result.add(e);
                result.addAll(e.findByProperty(name, value));
            }
        }
        return result;
    }

    public void walk(Consumer<DOMTreeNode> visitor) {
        visitor.accept(this);
        for (DOMTreeNode c : children) {
            if (c instanceof DOMTreeElement e) e.walk(visitor);
            else visitor.accept(c);
        }
    }

    @Override
    public String render(String indent) {
        StringBuilder sb = new StringBuilder(indent).append("<").append(getTag());
        element.propertyList.getAssignedProperties().forEach((k, v) ->
                sb.append(" ").append(k).append("=\"").append(v.getValue()).append("\""));
        Map<String, Object> styles = element.getStyle().getAssignedStyles();
        if (!styles.isEmpty()) {
            sb.append(" style=\"");
            styles.forEach((k, v) -> sb.append(k).append(":").append(v).append(";"));
            sb.append("\"");
        }
        if (children.isEmpty()) return sb.append("/>\n").toString();
        sb.append(">\n");
        for (DOMTreeNode c : children) sb.append(c.render(indent + "  "));
        return sb.append(indent).append("</").append(getTag()).append(">\n").toString();
    }
}