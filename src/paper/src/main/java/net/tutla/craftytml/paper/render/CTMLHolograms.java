package net.tutla.craftytml.paper.render;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.Attachment;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;

/**
 * All holograms on the server by id, ticked by one task. Filled by {@link HologramRenderer} or directly via {@link
 * #spawn}.
 *
 * <p>The location is the centre, facing its direction. Spawning under an existing id replaces it. Not saved across
 * restarts.
 */
public final class CTMLHolograms {
    /** Click reach in blocks, same as block reach. */
    static final double REACH = 6.0;

    private final Plugin plugin;
    private final NamespacedKey entityKey;
    private final Map<String, CTMLHologram> holograms = new LinkedHashMap<>();
    private BukkitTask task;
    private int ticks;

    public CTMLHolograms(Plugin plugin){
        this.plugin = plugin;
        this.entityKey = new NamespacedKey(plugin, "hologram_entity");
    }

    /** Starts ticking after removing leftovers from a crash or reload. */
    public void start(){
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity e : world.getEntities()) {
                if (e.getPersistentDataContainer().has(entityKey, PersistentDataType.BYTE)) {
                    e.remove();
                    removed++;
                }
            }
        }
        if (removed > 0) plugin.getLogger().info("Removed " + removed + " orphaned ctml hologram entities.");
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    /** Removes all holograms and stops ticking. */
    public void shutdown(){
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (CTMLHologram hologram : List.copyOf(holograms.values())) hologram.remove();
        holograms.clear();
    }

    public CTMLHologram spawn(String id, Location at, DOMTreeElement tree, DOMContext ctx){
        return spawn(id, at, tree, ctx, CTMLHologram.Settings.DEFAULT);
    }

    /** Same, with a custom size. */
    public CTMLHologram spawn(String id, Location at, DOMTreeElement tree, DOMContext ctx, CTMLWindow.Frame frame){
        return spawn(id, at, tree, ctx, CTMLHologram.Settings.DEFAULT.withFrame(frame));
    }

    /**
     * Places a shared tree under an id, replacing any existing one. For per-player, use {@link #spawn(String, Location,
     * Function, CTMLHologram.Settings)}.
     */
    public CTMLHologram spawn(String id, Location at, DOMTreeElement tree, DOMContext ctx, CTMLHologram.Settings settings){
        requireShared(settings);
        return stand(id, at, new CTMLHologram(this, id, tree, ctx, settings));
    }

    /**
     * Places a per-player hologram: the factory builds each nearby player a private tree, or returns null to show them
     * nothing.
     */
    public CTMLHologram spawn(String id, Location at, Function<Player, CTMLHologram.Content> factory,
                              CTMLHologram.Settings settings){
        return stand(id, at, new CTMLHologram(this, id, factory, settings.withPerPlayer(true)));
    }

    /** Attaches a shared tree to an online player under an id, turning to face each viewer. */
    public CTMLHologram spawn(String id, Attachment to, DOMTreeElement tree, DOMContext ctx){
        return spawn(id, to, tree, ctx, CTMLHologram.Settings.DEFAULT.withFacing(CTMLSurface.Facing.CAMERA));
    }

    /** Same, with settings. A fixed one keeps facing the way the player looks now. */
    public CTMLHologram spawn(String id, Attachment to, DOMTreeElement tree, DOMContext ctx, CTMLHologram.Settings settings){
        requireShared(settings);
        return put(id, new CTMLHologram(this, id, tree, ctx, settings), hologram -> hologram.attach(to));
    }

    /** Attaches a per-player hologram to an online player: everyone near them sees a private tree above them. */
    public CTMLHologram spawn(String id, Attachment to, Function<Player, CTMLHologram.Content> factory,
                              CTMLHologram.Settings settings){
        return put(id, new CTMLHologram(this, id, factory, settings.withPerPlayer(true)), hologram -> hologram.attach(to));
    }

    private static void requireShared(CTMLHologram.Settings settings){
        if (settings.perPlayer()) {
            throw new IllegalArgumentException("one tree cannot be every player's own: hand a factory for a per-player hologram");
        }
    }

    private CTMLHologram stand(String id, Location at, CTMLHologram hologram){
        if (at.getWorld() == null) throw new IllegalArgumentException("a hologram needs a world to stand in");
        return put(id, hologram, it -> it.place(at));
    }

    private CTMLHologram put(String id, CTMLHologram hologram, Consumer<CTMLHologram> placing){
        remove(id);
        try {
            placing.accept(hologram);
        } catch (RuntimeException e) {
            hologram.remove();
            throw e;
        }
        holograms.put(id, hologram);
        return hologram;
    }

    /**
     * Attaches a standing hologram to an online player. Moving it detaches it again. False if the id doesn't exist.
     */
    public boolean attach(String id, Attachment to){
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) return false;
        hologram.attach(to);
        return true;
    }

    /** Moves a hologram. False if the id doesn't exist. */
    public boolean move(String id, Location to){
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) return false;
        hologram.place(to);
        return true;
    }

    /** Moves a hologram and sets its roll. False if the id doesn't exist. */
    public boolean move(String id, Location to, double roll){
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) return false;
        hologram.place(to, roll);
        return true;
    }

    /** Removes a hologram. False if the id doesn't exist. */
    public boolean remove(String id){
        CTMLHologram hologram = holograms.remove(id);
        if (hologram == null) return false;
        hologram.remove();
        return true;
    }

    /** The hologram with this id, or null. */
    public CTMLHologram get(String id){
        return holograms.get(id);
    }

    /** All holograms, in creation order. */
    public List<CTMLHologram> all(){
        return List.copyOf(holograms.values());
    }

    /** The nearest hologram the player looks at within reach, or null. */
    CTMLHologram lookedAt(Player player){
        CTMLHologram nearest = null;
        double best = REACH;
        for (CTMLHologram hologram : holograms.values()) {
            double[] hit = hologram.lookedAt(player, REACH);
            if (hit != null && hit[2] <= best) {
                best = hit[2];
                nearest = hologram;
            }
        }
        return nearest;
    }

    /** The hologram this hitbox entity belongs to, or null. */
    CTMLHologram owning(Entity entity){
        for (CTMLHologram hologram : holograms.values()) if (hologram.owns(entity)) return hologram;
        return null;
    }

    /** Lets go of a player who left, and takes down what was attached to them. */
    void forget(UUID player){
        for (CTMLHologram hologram : all()) {
            hologram.forget(player);
            if (hologram.attachment() != null && hologram.attachment().player().equals(player)) remove(hologram.id());
        }
    }

    int now(){
        return ticks;
    }

    private void tick(){
        ticks++;
        for (CTMLHologram hologram : List.copyOf(holograms.values())) {
            try {
                hologram.tick(ticks);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "ctml hologram " + hologram.id() + " failed to tick, so it was taken down", e);
                remove(hologram.id());
            }
        }
    }

    Plugin plugin(){ return plugin; }
    NamespacedKey entityKey(){ return entityKey; }
}
