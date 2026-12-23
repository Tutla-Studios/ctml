package net.tutla.craftytml.client.command;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.tutla.craftytml.client.CraftytmlClient;
import net.tutla.craftytml.client.dom.CTMLCallback;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.CTMLHologram;
import net.tutla.craftytml.client.render.CTMLHud;
import net.tutla.craftytml.client.render.CTMLScreen;
import net.tutla.craftytml.client.tums.CtmlCallbacks;
import net.tutla.tums.fabric.FabricPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * What {@code /ctml} and Tums scripts have open on this client, and the variables and callback commands set on it, by
 * name. Changes apply to everything showing under that name and to what is shown under it later.
 */
public final class ExecutedUIs {
    /** The last screen opened here, which may be closed by now. */
    private record Opened(String name, CTMLScreen screen, DOMContext ctx) {}

    private final Map<String, Map<String, Object>> variables = new HashMap<>();
    private final Map<String, Map<String, String>> callbacks = new HashMap<>();
    private final Map<String, CTMLHud> huds = new LinkedHashMap<>();
    private Opened opened;

    /**
     * Context for a ui shown under a name: the name's variables and callbacks, then the given ones.
     *
     * @param from the ui it was opened from, whose {@code ctml on} blocks in scripts it has too, or null
     */
    public DOMContext context(String name, String from, DOMTreeElement tree, Map<String, String> given){
        DOMContext ctx = CtmlCallbacks.context(tree, name, from, () -> {
            LocalPlayer you = Minecraft.getInstance().player;
            return you == null ? null : new FabricPlayer("event_player", you);
        });
        variables(name).forEach(ctx::putVariable);
        callbacks(name).forEach((callback, command) -> ctx.putCallBack(callback, command(command)));
        given.forEach((callback, command) -> ctx.putCallBack(callback, command(command)));
        return ctx;
    }

    /** Opens a tree as a screen. One of these replaces another, rather than closing back to it. */
    public void open(String name, DOMTreeElement tree, DOMContext ctx){
        Minecraft client = Minecraft.getInstance();
        Screen under = client.gui.screen();
        if (opened != null && under == opened.screen()) under = opened.screen().getParent();
        opened = new Opened(name, new CTMLScreen(name, tree, under, ctx), ctx);
        client.setScreenAndShow(opened.screen());
    }

    /** The name of the screen that is open, or null if it is not one of these. */
    public String open(){
        return opened != null && Minecraft.getInstance().gui.screen() == opened.screen() ? opened.name() : null;
    }

    /** The huds being drawn, by name. */
    public Map<String, CTMLHud> huds(){
        return huds;
    }

    // ---- variables and callbacks ----

    /** Sets a variable on a name. Returns how many open uis it reached. */
    public int putVariable(String name, String variable, Object value){
        variables.computeIfAbsent(name, n -> new LinkedHashMap<>()).put(variable, value);
        List<DOMContext> showing = showing(name);
        for (DOMContext ctx : showing) ctx.putVariable(variable, value);
        return showing.size();
    }

    /** Removes a variable. Returns whether it existed. */
    public boolean removeVariable(String name, String variable){
        for (DOMContext ctx : showing(name)) ctx.removeVariable(variable);
        return remove(variables, name, variable);
    }

    /** A variable's value: the one set on the name, or else the one an open ui of that name has. Null if there is none. */
    public Object variable(String name, String variable){
        Map<String, Object> set = variables(name);
        if (set.containsKey(variable)) return set.get(variable);
        for (DOMContext ctx : showing(name)) {
            Object value = ctx.getVariableValue(variable);
            if (value != null) return value;
        }
        return null;
    }

    /** A name's variables in insertion order, empty if it has none. */
    public Map<String, Object> variables(String name){
        return new LinkedHashMap<>(variables.getOrDefault(name, Map.of()));
    }

    /** Sets a callback command on a name. Returns how many open uis it reached. */
    public int putCallback(String name, String callback, String command){
        callbacks.computeIfAbsent(name, n -> new LinkedHashMap<>()).put(callback, command);
        List<DOMContext> showing = showing(name);
        for (DOMContext ctx : showing) ctx.putCallBack(callback, command(command));
        return showing.size();
    }

    /** Removes a callback. Returns whether it existed. */
    public boolean removeCallback(String name, String callback){
        if (!remove(callbacks, name, callback)) return false;
        // a context has no way to forget a name, but one that leads nowhere is the same as none
        for (DOMContext ctx : showing(name)) ctx.putCallBack(callback, null);
        return true;
    }

    /** A name's callback commands, empty if it has none. */
    public Map<String, String> callbacks(String name){
        return new LinkedHashMap<>(callbacks.getOrDefault(name, Map.of()));
    }

    /** Every name with something set on it or showing under it. */
    public Set<String> names(){
        Set<String> names = new TreeSet<>(variables.keySet());
        names.addAll(callbacks.keySet());
        names.addAll(huds.keySet());
        if (open() != null) names.add(open());
        for (CTMLHologram hologram : CraftytmlClient.holograms().all()) names.add(hologram.id());
        return names;
    }

    /** The contexts of everything showing under a name. */
    private List<DOMContext> showing(String name){
        List<DOMContext> all = new ArrayList<>();
        if (name.equals(open())) all.add(opened.ctx());
        CTMLHud hud = huds.get(name);
        if (hud != null) all.add(hud.getDomCtx());
        CTMLHologram hologram = CraftytmlClient.holograms().get(name);
        if (hologram != null) all.add(hologram.context());
        return all;
    }

    private static <V> boolean remove(Map<String, Map<String, V>> from, String name, String key){
        Map<String, V> set = from.get(name);
        boolean had = set != null && set.remove(key) != null;
        if (set != null && set.isEmpty()) from.remove(name);
        return had;
    }

    /** A callback that has you run a command on press, with {@code {player}} replaced by your name. */
    private static Consumer<CTMLCallback> command(String command){
        String line = command.startsWith("/") ? command.substring(1) : command;
        return callback -> {
            LocalPlayer you = Minecraft.getInstance().player;
            if (!callback.isPress() || you == null) return;
            you.connection.sendCommand(line.replace("{player}", you.getName().getString()));
        };
    }
}
