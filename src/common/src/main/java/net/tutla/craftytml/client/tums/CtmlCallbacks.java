package net.tutla.craftytml.client.tums;

import net.tutla.craftytml.client.ctml.element.input.FormControl;
import net.tutla.craftytml.client.ctml.element.input.Input;
import net.tutla.craftytml.client.dom.CTMLCallback.CallbackType;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.interpreter.Interpreter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * The {@code ctml on} blocks of every script, by the ui and the callback they answer.
 *
 * <p>Each time one is called for, a copy of it runs on a thread of its own with variables of its own, so calls overlap
 * and a wait in one holds nothing else up. They are looked up as a callback fires, so an open ui has the newest.
 */
public final class CtmlCallbacks {
    /** What a block is called for. PRESS is a press or a changed value, and the only one that needs no word. */
    enum Event {
        PRESS, HOVER, DRAG, RIGHT_CLICK, MIDDLE_CLICK;

        String word(){
            return name().toLowerCase();
        }

        static Event of(CallbackType type){
            return switch (type) {
                case LEFT_CLICK, INPUT -> PRESS;
                case RIGHT_CLICK -> RIGHT_CLICK;
                case MIDDLE_CLICK -> MIDDLE_CLICK;
                case HOVER -> HOVER;
                case DRAG -> DRAG;
            };
        }
    }

    private record Key(String callback, Event event) {}

    private static final Map<String, Map<Key, Interpreter>> BLOCKS = new HashMap<>();

    private static final ExecutorService CALLS = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "CraftyTML callback");
        thread.setDaemon(true); // a script that never ends does not keep the game from closing
        return thread;
    });

    private CtmlCallbacks(){}

    // ---- the register ----

    /** Keeps a block, replacing the one that answered the same. Its data is what every call starts from. */
    static synchronized void put(String ui, String callback, Event event, Interpreter block){
        BLOCKS.computeIfAbsent(ui, u -> new LinkedHashMap<>()).put(new Key(callback, event), block);
    }

    /** Forgets every block of a callback. Calls that are running finish. */
    static synchronized void remove(String ui, String callback){
        Map<Key, Interpreter> blocks = BLOCKS.get(ui);
        if (blocks == null) return;
        blocks.keySet().removeIf(key -> key.callback().equals(callback));
        if (blocks.isEmpty()) BLOCKS.remove(ui);
    }

    /** The callbacks of a ui that have a block. */
    static synchronized List<String> names(String ui){
        return new ArrayList<>(BLOCKS.getOrDefault(ui, Map.of()).keySet().stream().map(Key::callback).distinct().toList());
    }

    private static synchronized Interpreter find(String ui, Key key){
        return BLOCKS.getOrDefault(ui, Map.of()).get(key);
    }

    // ---- being called ----

    /**
     * A context whose callbacks go to the scripts' blocks first, and to its own where there is none.
     *
     * @param id     the name the ui is shown under, whose blocks win
     * @param ui     the ui it was opened from, whose blocks it has too, or null
     * @param player makes event_player as a callback fires, or null if there is nobody
     */
    public static DOMContext context(DOMTreeElement tree, String id, String ui, Supplier<? extends Variable> player){
        return new DOMContext(tree) {
            @Override
            public boolean fire(CallbackType type, DOMTreeElement element, int keycode){
                String name = element == null ? null : element.getCallback();
                if (name != null) {
                    Key key = new Key(name, Event.of(type));
                    Interpreter block = find(id, key);
                    if (block == null && ui != null) block = find(ui, key);
                    if (block != null) {
                        call(block, id, type, element, player.get());
                        return true;
                    }
                }
                return super.fire(type, element, keycode);
            }
        };
    }

    /** Everything about the event is read here, on the game's thread, and only the block runs on another. */
    private static void call(Interpreter block, String id, CallbackType type, DOMTreeElement element, Variable player){
        Map<String, Object> event = new HashMap<>();
        event.put("event_ui", id);
        event.put("event_id", element.getId());
        event.put("event_value", value(element));
        event.put("event_type", word(type, element));
        CALLS.execute(() -> {
            try {
                Interpreter run = block.clone();
                run.data = block.data.copy();
                run.data.vars.put("event_player", player != null ? player : new Variable("event_player", null, null));
                event.forEach((name, value) -> run.data.vars.put(name, new Variable(name, value, null)));
                run.compile();
            } catch (RuntimeException e) {
                e.printStackTrace(); // a script's own mistakes are printed already, this is anything else
            }
        });
    }

    /** What a control holds, with a number as a number and a checkbox as whether it is ticked, or a value property. */
    private static Object value(DOMTreeElement element){
        if (element.getElement() instanceof Input input) {
            switch (input.kind()) {
                case CHECKBOX -> { return input.isChecked(); }
                case NUMBER, RANGE -> {
                    try {
                        return Double.parseDouble(input.value());
                    } catch (NumberFormatException e) {
                        return null; // nothing typed yet
                    }
                }
                default -> { return input.value(); }
            }
        }
        if (element.getElement() instanceof FormControl control) return control.value();
        return element.getPropertyValue("value");
    }

    /** A button is told of as INPUT too, but whoever wrote the script clicked it. */
    private static String word(CallbackType type, DOMTreeElement element){
        return switch (type) {
            case INPUT -> element.firesInput() ? "click" : "input";
            case LEFT_CLICK -> "click";
            default -> Event.of(type).word();
        };
    }
}
