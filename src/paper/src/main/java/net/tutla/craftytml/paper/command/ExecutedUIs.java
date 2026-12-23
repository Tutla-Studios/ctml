package net.tutla.craftytml.paper.command;

import net.tutla.craftytml.client.dom.CTMLCallback;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.tums.CtmlCallbacks;
import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.render.CTMLClicks;
import net.tutla.craftytml.paper.render.CTMLHologram;
import net.tutla.craftytml.paper.render.CTMLWindow;
import net.tutla.tums.paper.PaperPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Variables and callback commands for {@code /ctml execute} uis, by name. Changes apply to all open windows with that
 * name and to later executions.
 *
 * <p>Only strings are stored; trees live in their windows. Empty names are dropped.
 */
public final class ExecutedUIs {
    /** What one ui name has had set on it. */
    private record Profile(Map<String, Object> variables, Map<String, String> callbacks) {
        boolean isEmpty(){ return variables.isEmpty() && callbacks.isEmpty(); }
    }

    private final Map<String, Profile> profiles = new HashMap<>();

    /** Context for an executed window: the name's variables and callbacks, then the given ones. */
    public DOMContext context(String name, DOMTreeElement tree, Player player, Map<String, String> callbacks){
        UUID owner = player.getUniqueId();
        return context(name, tree, () -> Bukkit.getPlayer(owner), callbacks);
    }

    /** Same, for a hologram: the presser is resolved when a callback runs. */
    public DOMContext context(String name, DOMTreeElement tree, Supplier<Player> presser, Map<String, String> callbacks){
        return context(name, null, tree, presser, callbacks);
    }

    /** Same, opened from another ui, whose {@code ctml on} blocks in scripts it has too. */
    public DOMContext context(String name, String from, DOMTreeElement tree, Supplier<Player> presser, Map<String, String> callbacks){
        DOMContext ctx = CtmlCallbacks.context(tree, name, from, () -> {
            Player player = CTMLClicks.player() != null ? CTMLClicks.player() : presser.get();
            return player == null ? null : new PaperPlayer("event_player", player);
        });
        Profile profile = profiles.get(name);
        if (profile != null) {
            profile.variables().forEach(ctx::putVariable);
            profile.callbacks().forEach((callback, command) -> ctx.putCallBack(callback, command(presser, command)));
        }
        callbacks.forEach((callback, command) -> ctx.putCallBack(callback, command(presser, command)));
        return ctx;
    }

    /** Trees of the hologram with this id (names and ids are shared): one if shared, one per player otherwise. */
    private static List<CTMLHologram.View> hologramViews(String name){
        CTMLHologram hologram = CraftytmlPaper.holograms().get(name);
        return hologram == null ? List.of() : hologram.views();
    }

    /** Sets a variable on a name. Returns how many open windows it reached. */
    public int putVariable(String name, String variable, Object value){
        profile(name).variables().put(variable, value);
        List<CTMLWindow> open = CraftytmlPaper.windows().named(name);
        for (CTMLWindow window : open) window.context().putVariable(variable, value);
        List<CTMLHologram.View> views = hologramViews(name);
        for (CTMLHologram.View view : views) view.context().putVariable(variable, value);
        return open.size() + views.size();
    }

    /** Removes a variable. Returns whether it existed. */
    public boolean removeVariable(String name, String variable){
        Profile profile = profiles.get(name);
        boolean had = profile != null && profile.variables().remove(variable) != null;
        for (CTMLWindow window : CraftytmlPaper.windows().named(name)) window.context().removeVariable(variable);
        for (CTMLHologram.View view : hologramViews(name)) view.context().removeVariable(variable);
        forgetIfEmpty(name);
        return had;
    }

    /** Sets a callback command on a name. Returns how many open windows it reached. */
    public int putCallback(String name, String callback, String command){
        profile(name).callbacks().put(callback, command);
        List<CTMLWindow> open = CraftytmlPaper.windows().named(name);
        for (CTMLWindow window : open) {
            UUID owner = window.owner();
            window.context().putCallBack(callback, command(() -> Bukkit.getPlayer(owner), command));
        }
        List<CTMLHologram.View> views = hologramViews(name);
        for (CTMLHologram.View view : views) view.context().putCallBack(callback, command(view::presser, command));
        return open.size() + views.size();
    }

    /** Removes a callback. Returns whether it existed. */
    public boolean removeCallback(String name, String callback){
        Profile profile = profiles.get(name);
        boolean had = profile != null && profile.callbacks().remove(callback) != null;
        // a context has no way to forget a name, but one that leads nowhere is the same as none
        for (CTMLWindow window : CraftytmlPaper.windows().named(name)) window.context().putCallBack(callback, null);
        for (CTMLHologram.View view : hologramViews(name)) view.context().putCallBack(callback, null);
        forgetIfEmpty(name);
        return had;
    }

    /** A variable's value: the one set on the name, or else the one an open ui of that name has. Null if there is none. */
    public Object variable(String name, String variable){
        Profile profile = profiles.get(name);
        if (profile != null && profile.variables().containsKey(variable)) return profile.variables().get(variable);
        for (CTMLWindow window : CraftytmlPaper.windows().named(name)) {
            Object value = window.context().getVariableValue(variable);
            if (value != null) return value;
        }
        for (CTMLHologram.View view : hologramViews(name)) {
            Object value = view.context().getVariableValue(variable);
            if (value != null) return value;
        }
        return null;
    }

    /** A name's variables in insertion order, or null. */
    public Map<String, Object> variables(String name){
        Profile profile = profiles.get(name);
        return profile == null || profile.variables().isEmpty() ? null : new LinkedHashMap<>(profile.variables());
    }

    /** A name's callback commands, or null. */
    public Map<String, String> callbacks(String name){
        Profile profile = profiles.get(name);
        return profile == null || profile.callbacks().isEmpty() ? null : Map.copyOf(profile.callbacks());
    }

    /** Names with anything set, for tab completion. */
    public Iterable<String> names(){
        return profiles.keySet();
    }

    private Profile profile(String name){
        return profiles.computeIfAbsent(name, n -> new Profile(new LinkedHashMap<>(), new LinkedHashMap<>()));
    }

    private void forgetIfEmpty(String name){
        Profile profile = profiles.get(name);
        if (profile != null && profile.isEmpty()) profiles.remove(name);
    }

    /**
     * A callback that runs a console command on press, with {@code {player}} replaced by the presser. Hovers run
     * nothing.
     */
    private static Consumer<CTMLCallback> command(Supplier<Player> presser, String command){
        String line = command.startsWith("/") ? command.substring(1) : command;
        return callback -> {
            if (!callback.isPress()) return;
            Player player = presser.get();
            if (player == null) return;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line.replace("{player}", player.getName()));
        };
    }
}
