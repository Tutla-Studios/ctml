package net.tutla.craftytml.paper.render;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Open ctml windows, at most one per player, ticked by one task. Opened via {@link WindowRenderer}.
 *
 * <p>A {@code UIRegistry} tree is shared: everyone it's opened for sees the same elements, callbacks and hover/active
 * state. Use {@code CTMLAPI.buildUI} for a separate tree per player.
 */
public final class CTMLWindows {
    private final Plugin plugin;
    private final Map<UUID, CTMLWindow> windows = new HashMap<>();
    private final NamespacedKey entityKey;
    private final NamespacedKey walkSpeedKey;
    private final NamespacedKey flySpeedKey;
    private final NamespacedKey jumpModifierKey;
    private BukkitTask task;
    /** Own tick counter (only Paper exposes the server tick). */
    private int ticks;

    public CTMLWindows(Plugin plugin){
        this.plugin = plugin;
        this.entityKey = new NamespacedKey(plugin, "window_entity");
        this.walkSpeedKey = new NamespacedKey(plugin, "saved_walk_speed");
        this.flySpeedKey = new NamespacedKey(plugin, "saved_fly_speed");
        this.jumpModifierKey = new NamespacedKey(plugin, "freeze_jump");
    }

    /** Starts the tick task and cleans up crash or reload leftovers. */
    public void start(){
        purgeOrphanEntities();
        for (Player p : Bukkit.getOnlinePlayers()) restoreLeftovers(p);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    /** Closes every window and stops ticking. */
    public void shutdown(){
        if (task != null) {
            task.cancel();
            task = null;
        }
        closeAll();
    }

    public void open(Player player, String name, DOMTreeElement tree, DOMContext ctx){
        open(player, name, tree, ctx, CTMLWindow.Frame.DEFAULT);
    }

    /**
     * Opens a tree for a player under a name (for {@link #named}), replacing any open window. The tree isn't kept after
     * it closes.
     */
    public void open(Player player, String name, DOMTreeElement tree, DOMContext ctx, CTMLWindow.Frame frame){
        open(player, name, tree, ctx, frame, CTMLWindow.Position.AHEAD);
    }

    /** Same, at a position other than straight ahead. */
    public void open(Player player, String name, DOMTreeElement tree, DOMContext ctx, CTMLWindow.Frame frame,
                     CTMLWindow.Position position){
        close(player); // the old one goes first, which also gives the player their speed back
        CTMLWindow window = new CTMLWindow(this, player, name, tree, ctx, frame, position);
        try {
            window.open(player);
        } catch (RuntimeException e) {
            window.destroy(player);
            throw e;
        }
        windows.put(player.getUniqueId(), window);
        window.tick(player, ticks); // the cursor goes where they are looking straight away
    }

    /** Closes the player's window. False if none. */
    public boolean close(Player player){
        CTMLWindow window = windows.remove(player.getUniqueId());
        if (window == null) return false;
        window.destroy(player);
        return true;
    }

    public void closeAll(){
        for (CTMLWindow window : List.copyOf(windows.values())) {
            windows.remove(window.owner());
            window.destroy(Bukkit.getPlayer(window.owner()));
        }
    }

    public boolean isOpen(Player player){
        return windows.containsKey(player.getUniqueId());
    }

    /** All open windows. */
    public List<CTMLWindow> all(){
        return List.copyOf(windows.values());
    }

    /** Open windows with this name. */
    public List<CTMLWindow> named(String name){
        List<CTMLWindow> found = new java.util.ArrayList<>();
        for (CTMLWindow window : windows.values()) if (window.name().equals(name)) found.add(window);
        return found;
    }

    CTMLWindow window(Player player){
        return windows.get(player.getUniqueId());
    }

    int now(){
        return ticks;
    }

    private void tick(){
        ticks++;
        if (windows.isEmpty()) return;
        for (CTMLWindow window : List.copyOf(windows.values())) { // a window can close part way through
            Player player = Bukkit.getPlayer(window.owner());
            if (player == null || !player.isValid() || player.getWorld() != window.world()) {
                windows.remove(window.owner());
                window.destroy(player);
                continue;
            }
            boolean ok;
            try {
                ok = window.tick(player, ticks);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "a ctml window failed to tick, so it was closed", e);
                ok = false;
            }
            if (!ok) close(player);
        }
    }

    /**
     * Restores speeds and removes the jump modifier left by an unclosed window. Runs for online players on enable and
     * on join.
     */
    void restoreLeftovers(Player player){
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        Float walk = pdc.get(walkSpeedKey, PersistentDataType.FLOAT);
        Float fly = pdc.get(flySpeedKey, PersistentDataType.FLOAT);
        if (walk != null) player.setWalkSpeed(walk);
        if (fly != null) player.setFlySpeed(fly);
        clearFreezeData(player);
    }

    void clearFreezeData(Player player){
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        pdc.remove(walkSpeedKey);
        pdc.remove(flySpeedKey);
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) removeJumpModifier(jump);
    }

    /** Removes the freeze jump modifier by key (works on Spigot and Paper). */
    void removeJumpModifier(AttributeInstance jump){
        for (AttributeModifier modifier : List.copyOf(jump.getModifiers())) {
            if (jumpModifierKey.equals(modifier.getKey())) jump.removeModifier(modifier);
        }
    }

    /** Removes window entities left in loaded chunks by a reload that skipped onDisable. */
    private void purgeOrphanEntities(){
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity e : world.getEntities()) {
                if (e.getPersistentDataContainer().has(entityKey, PersistentDataType.BYTE)) {
                    e.remove();
                    removed++;
                }
            }
        }
        if (removed > 0) plugin.getLogger().info("Removed " + removed + " orphaned ctml window entities.");
    }

    Plugin plugin(){ return plugin; }
    NamespacedKey entityKey(){ return entityKey; }
    NamespacedKey walkSpeedKey(){ return walkSpeedKey; }
    NamespacedKey flySpeedKey(){ return flySpeedKey; }
    NamespacedKey jumpModifierKey(){ return jumpModifierKey; }
}
