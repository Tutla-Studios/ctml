package net.tutla.craftytml.client.dom;

import net.tutla.craftytml.client.dom.CTMLCallback.CallbackType;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * What a screen's scripts and callbacks use: host variables, callbacks registered by name, and the tree with lookup by
 * id.
 *
 * <p>Every element has an id; unnamed ones get a generated id when the context is built, so {@link #getElementById} can
 * reach anything.
 *
 * <p>Every displayed string goes through {@link #resolve}, so ${name} shows the variable's current value. Changing a
 * variable via putVariable is all it takes to update the screen.
 *
 * <p>{@link #rememberState} and {@link #restoreState} save and restore drag and scroll positions; nothing calls them
 * automatically.
 */
public class DOMContext {
    private final HashMap<String, Object> variables = new HashMap<>();
    private final HashMap<String, Consumer<CTMLCallback>> callbacks = new HashMap<>();
    private final DOMTreeElement headNode;

    public DOMContext(DOMTreeElement element){
        headNode = element;
        nameEverything();
        if (headNode != null) {
            headNode.adopt(this);
            refresh(); // the strings were written before there was anything to read them against
        }
    }

    public DOMTreeElement getHeadNode(){
        return headNode;
    }

    public Consumer<CTMLCallback> getCallbackFromName(String name) {
        return callbacks.get(name);
    }

    public void putCallBack(String name, Consumer<CTMLCallback> consumer){
        callbacks.put(name, consumer);
    }

    /**
     * Sets a variable and refreshes every string that uses it. Always go through this; changing the map directly won't
     * redraw.
     */
    public void putVariable(String name, Object value){
        if (name == null) return;
        if (Objects.equals(variables.get(name), value) && variables.containsKey(name)) return;
        variables.put(name, value);
        refresh();
    }

    /** Removes a variable; strings using it then show it as empty. */
    public void removeVariable(String name){
        if (name == null || !variables.containsKey(name)) return;
        variables.remove(name);
        refresh();
    }

    public Object getVariableValue(String name){
        return variables.get(name);
    }

    public Map<String, Object> getVariables(){
        return Collections.unmodifiableMap(variables);
    }

    /**
     * Fills ${name} with the variable's value, or nothing if unset. $${ escapes a literal ${. Strings without ${ are
     * returned as-is.
     */
    public String resolve(String raw){
        if (raw == null) return null;
        int at = raw.indexOf("${");
        if (at < 0) return raw;

        StringBuilder out = new StringBuilder(raw.length());
        int from = 0;
        while (at >= 0) {
            if (at > 0 && raw.charAt(at - 1) == '$') { // $${ was written, so ${ is meant
                out.append(raw, from, at - 1).append("${");
                from = at + 2;
                at = raw.indexOf("${", from);
                continue;
            }

            int close = raw.indexOf('}', at + 2);
            if (close < 0) break; // nothing closes it, so the rest of the string is just a string

            out.append(raw, from, at);
            Object value = variables.get(raw.substring(at + 2, close).strip());
            if (value != null) out.append(value);
            from = close + 1;
            at = raw.indexOf("${", from);
        }
        return out.append(raw, from, raw.length()).toString();
    }

    /** Whether the string contains a ${ for {@link #resolve}. */
    public static boolean hasVariables(String raw){
        return raw != null && raw.contains("${");
    }

    /**
     * Re-resolves every element using a variable: text is relaid out and class lists re-parsed. Elements without ${ are
     * skipped.
     */
    public void refresh(){
        if (headNode == null) return;
        headNode.walk(node -> {
            if (node instanceof DOMTreeText run) {
                if (hasVariables(run.getWrittenText())) run.touched();
                return;
            }
            if (node instanceof DOMTreeElement element) element.rereadVariables();
        });
    }

    /**
     * Calls the element's callback if it names one that is registered. Returns whether one was called, so the caller
     * can consume the event.
     */
    public boolean fire(CallbackType type, DOMTreeElement element, int keycode){
        if (element == null) return false;
        String name = element.getCallback();
        if (name == null) return false;

        Consumer<CTMLCallback> callback = callbacks.get(name);
        if (callback == null) return false;
        callback.accept(new CTMLCallback(type, element, this, keycode));
        return true;
    }

    /** The element with this id under the head node, or null. */
    public DOMTreeElement getElementById(String id){
        if (id == null || headNode == null) return null;
        return search(headNode, id);
    }

    private static DOMTreeElement search(DOMTreeElement element, String id){
        if (id.equals(element.getId())) return element;
        for (DOMTreeElement child : element.getChildElements()) {
            DOMTreeElement found = search(child, id);
            if (found != null) return found;
        }
        return null;
    }

    /** Saved drag and scroll state per tree key. In memory only, lost on restart. */
    private static final Map<String, Map<String, State>> KEPT = new HashMap<>();

    /** One element's saved drag share and scroll offset. */
    private record State(float dragX, float dragY, int scrollX, int scrollY,
                         float scrollShareX, float scrollShareY) {

        static State of(DOMTreeElement element){
            return new State(element.getDragShareX(), element.getDragShareY(),
                    element.getScrollX(), element.getScrollY(),
                    element.getScrollShareX(), element.getScrollShareY());
        }

        /** Whether nothing was moved (shares below zero mean unset). */
        boolean isEmpty(){
            return dragX < 0 && dragY < 0 && scrollX == 0 && scrollY == 0
                    && scrollShareX < 0 && scrollShareY < 0;
        }

        void putOn(DOMTreeElement element){
            if (dragX >= 0 || dragY >= 0) element.setDragShare(dragX, dragY);
            element.setScrollOffset(scrollX, scrollY);
            // the share goes on last, since the pixels above forget it, and it is the one that is
            // believed: the window this is being put back into may be nothing like the one it left
            element.setScrollShare(scrollShareX, scrollShareY);
        }
    }

    /**
     * Saves the tree's drag and scroll state under a key. Returns how many elements were saved; saves nothing for zero.
     *
     * <p>Elements are matched by id, so only script-given ids survive a rebuilt tree.
     */
    public int rememberState(String key){
        if (key == null || headNode == null) return 0;
        Map<String, State> saved = new LinkedHashMap<>();

        headNode.walk(node -> {
            if (!(node instanceof DOMTreeElement element)) return;
            String id = element.getId();
            if (id == null) return;
            State state = State.of(element);
            if (!state.isEmpty()) saved.put(id, state);
        });

        if (saved.isEmpty()) KEPT.remove(key);
        else KEPT.put(key, saved);
        return saved.size();
    }

    /** Restores state saved under the key. Returns how many elements it applied to. */
    public int restoreState(String key){
        if (key == null || headNode == null) return 0;
        Map<String, State> saved = KEPT.get(key);
        if (saved == null || saved.isEmpty()) return 0;

        int[] reached = { 0 };
        headNode.walk(node -> {
            if (!(node instanceof DOMTreeElement element)) return;
            State state = saved.get(element.getId());
            if (state == null) return;
            state.putOn(element);
            reached[0]++;
        });
        return reached[0];
    }

    /** Deletes the state saved under a key. */
    public static void forgetState(String key){
        KEPT.remove(key);
    }

    /** Assigns ids to every unnamed element under the head node. */
    private void nameEverything(){
        if (headNode == null) return;
        headNode.walk(node -> {
            if (node instanceof DOMTreeElement element) element.getId();
        });
    }
}
