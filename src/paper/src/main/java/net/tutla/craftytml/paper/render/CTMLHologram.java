package net.tutla.craftytml.paper.render;

import net.tutla.craftytml.client.ctml.element.input.FormControl;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.CTMLEvents;
import net.tutla.craftytml.client.render.CTMLFocus;
import net.tutla.craftytml.client.render.CTMLLayout;
import net.tutla.craftytml.client.render.CTMLScroll;
import net.tutla.craftytml.client.render.CTMLStates;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Level;

/**
 * A ctml tree in the world: a {@link CTMLSurface} not tied to one player. Centred on its location. {@link
 * CTMLSurface.Facing#FIXED} faces the location's yaw and pitch, rolled by {@link Settings#roll()}; {@link
 * CTMLSurface.Facing#CAMERA} and {@link CTMLSurface.Facing#VERTICAL} turn to face each viewer client-side.
 *
 * <p>Shared or per player, per {@link Settings#perPlayer()}. Shared: one tree, so everyone sees each player's clicks,
 * hovers and drags. Per player: a factory builds each nearby player their own private tree.
 *
 * <p>Players aren't frozen. If anything is clickable, each player in reach gets a private cursor, and clicks work as in
 * a window via {@link CTMLClicks}: focus, then controls, then callbacks; draggables and scrollbars are picked up by one
 * click and dropped by the next. Scrolling the hotbar scrolls the box under their look (the slot is kept only if
 * something scrolled). hover: follows the nearest looking player; active: lights up on a press.
 *
 * <p>{@link View#presser()} is the last player to click, for callbacks. Holograms are not saved across restarts or
 * reloads.
 */
public final class CTMLHologram {
    /** A per-player hologram's tree and context for one player. */
    public record Content(DOMTreeElement tree, DOMContext ctx) {}

    /**
     * Hologram placement: facing, roll in degrees, per-player or shared, and size. Yaw and pitch come from the
     * location.
     */
    public record Settings(CTMLSurface.Facing facing, double roll, boolean perPlayer, CTMLWindow.Frame frame) {
        /** Fixed, no roll, shared, small-screen size. */
        public static final Settings DEFAULT = new Settings(CTMLSurface.Facing.FIXED, 0, false, CTMLWindow.Frame.DEFAULT);

        public Settings {
            if (facing == null) facing = CTMLSurface.Facing.FIXED;
            if (frame == null) frame = CTMLWindow.Frame.DEFAULT;
        }

        public Settings withFacing(CTMLSurface.Facing to){ return new Settings(to, roll, perPlayer, frame); }
        public Settings withRoll(double to){ return new Settings(facing, to, perPlayer, frame); }
        public Settings withPerPlayer(boolean to){ return new Settings(facing, roll, to, frame); }
        public Settings withFrame(CTMLWindow.Frame to){ return new Settings(facing, roll, perPlayer, to); }
    }

    private static final int CLICK_DEBOUNCE_TICKS = 4;
    /** Ticks a press holds active:, since the release is never seen. */
    private static final int PRESS_TICKS = 3;
    /** Distance within which a per-player hologram builds a player's tree. */
    private static final double VIEW_RANGE = 48;
    private static final String CURSOR_GLYPH = "●";

    private final CTMLHolograms holograms;
    private final String id;
    private Settings settings;
    /** The shared tree, or null if per player. */
    private final View shared;
    /** Builds each player's tree if per player, else null. */
    private final Function<Player, Content> factory;
    private final Map<UUID, View> views = new HashMap<>();
    /** Whether any tree has clickable content (enables hitbox and cursors). */
    private final boolean interactive;

    private Location location;
    private Interaction hitbox;
    private UUID lastPresser;

    /** A shared hologram: one tree for everyone. */
    CTMLHologram(CTMLHolograms holograms, String id, DOMTreeElement tree, DOMContext ctx, Settings settings){
        this.holograms = holograms;
        this.id = id;
        this.settings = settings;
        this.factory = null;
        this.shared = new View(null, tree, ctx);
        this.interactive = clickable(tree);
    }

    /** A per-player hologram: the factory builds each nearby player a private tree. */
    CTMLHologram(CTMLHolograms holograms, String id, Function<Player, Content> factory, Settings settings){
        this.holograms = holograms;
        this.id = id;
        this.settings = settings;
        this.factory = factory;
        this.shared = null;
        this.interactive = true; // the trees are not built yet, so there is nothing to look at to say otherwise
    }

    /** Its id. */
    public String id(){ return id; }

    /** Its settings. */
    public Settings settings(){ return settings; }

    /** Whether each player gets their own tree. */
    public boolean isPerPlayer(){ return shared == null; }

    /** Its centre, and facing when fixed. */
    public Location location(){ return location.clone(); }

    /** Whether anything in it is clickable. */
    public boolean isInteractive(){ return interactive; }

    /** The shared tree's context, or null if per player. */
    public DOMContext context(){ return shared == null ? null : shared.ctx; }

    /** All trees shown now: the shared one, or one per nearby player. */
    public List<View> views(){
        return shared != null ? List.of(shared) : List.copyOf(views.values());
    }

    /** All trees' contexts. */
    public List<DOMContext> contexts(){
        List<DOMContext> all = new ArrayList<>();
        for (View view : views()) all.add(view.ctx);
        return all;
    }

    /** Last player to click any of its trees, or null if none or they left. */
    public Player presser(){
        return lastPresser == null ? null : holograms.plugin().getServer().getPlayer(lastPresser);
    }

    // ---- standing ----

    /** Moves it to the location, facing its direction, keeping the roll. */
    void place(Location at){
        location = at.clone();
        for (View view : views()) view.place();

        if (hitbox != null && hitbox.isValid()) hitbox.remove();
        hitbox = null;
        if (interactive) {
            // empty handed right clicks at the air send the server nothing, so there is a box to aim at
            float size = (float) Math.max(settings.frame().widthBlocks(), settings.frame().heightBlocks());
            Location box = at.clone().subtract(0, size / 2, 0);
            box.setYaw(0);
            box.setPitch(0);
            hitbox = box.getWorld().spawn(box, Interaction.class, i -> {
                i.setPersistent(false);
                i.getPersistentDataContainer().set(holograms.entityKey(), PersistentDataType.BYTE, (byte) 1);
                i.setInteractionWidth(size);
                i.setInteractionHeight(size);
                i.setResponsive(false);
            });
        }
    }

    /** Moves it and sets a new roll. */
    void place(Location at, double roll){
        settings = settings.withRoll(roll);
        place(at);
    }

    /**
     * Per-tick update: refreshes, tracks viewers, and once a second respawns displays lost to chunk unloads (skipping
     * chunks nobody is near). Per-player holograms also build trees for arriving players and drop them for departed
     * ones.
     */
    void tick(int now){
        if (now % 20 == 0) {
            if (!location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return;
            if (shared == null) gather();
            boolean broken = interactive && (hitbox == null || !hitbox.isValid());
            for (View view : views()) broken |= !view.surface.intact();
            if (broken) place(location);
        }
        for (View view : views()) view.tick(now);
    }

    /** Builds trees for nearby players without one and drops far ones. */
    private void gather(){
        Set<UUID> near = new HashSet<>();
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) > VIEW_RANGE * VIEW_RANGE) continue;
            near.add(player.getUniqueId());
            if (views.containsKey(player.getUniqueId())) continue;
            Content content;
            try {
                content = factory.apply(player);
            } catch (RuntimeException e) {
                holograms.plugin().getLogger().log(Level.SEVERE, "hologram " + id + " could not build a tree for " + player.getName(), e);
                continue;
            }
            if (content == null || content.tree() == null) continue;
            View view = new View(player.getUniqueId(), content.tree(), content.ctx());
            views.put(player.getUniqueId(), view);
            view.place();
        }
        for (UUID gone : Set.copyOf(views.keySet())) {
            if (!near.contains(gone)) views.remove(gone).remove();
        }
    }

    /** The tree this player sees: shared or their own. */
    private View viewOf(Player player){
        return shared != null ? shared : views.get(player.getUniqueId());
    }

    /** Whether the entity is this hologram's hitbox. */
    boolean owns(Entity entity){
        return hitbox != null && hitbox.equals(entity);
    }

    /** Where the player's look hits their tree, as { x, y, distance } in layout pixels, or null if not in reach. */
    double[] lookedAt(Player player, double reach){
        View view = viewOf(player);
        return view == null ? null : view.lookedAt(player, reach);
    }

    /** Handles a player's click on their tree. */
    void click(Player player, int button, int now){
        View view = viewOf(player);
        if (view != null) view.click(player, button, now);
    }

    /** Handles a player's hotbar scroll. Returns whether anything scrolled. */
    boolean scroll(Player player, int notches){
        View view = viewOf(player);
        return view != null && view.scroll(player, notches);
    }

    /** Drops a departed player's clicks, cursor, held item and own tree. */
    void forget(UUID player){
        if (shared != null) shared.forget(player);
        View theirs = views.remove(player);
        if (theirs != null) theirs.remove();
    }

    void remove(){
        for (View view : views()) view.remove();
        views.clear();
        if (hitbox != null && hitbox.isValid()) hitbox.remove();
        hitbox = null;
    }

    /** Whether the tree has a callback, form control, draggable or scrollable box. */
    private static boolean clickable(DOMTreeElement tree){
        boolean[] found = { false };
        tree.walk(node -> {
            if (!(node instanceof DOMTreeElement element)) return;
            boolean scrolls = CTMLScroll.userScrolls(CTMLScroll.overflowX(element.getStyle()))
                    || CTMLScroll.userScrolls(CTMLScroll.overflowY(element.getStyle()));
            if (element.getCallback() != null || element.isDraggable() || scrolls
                    || element.getElement() instanceof FormControl control && CTMLClicks.isControl(control)) {
                found[0] = true;
            }
        });
        return found[0];
    }

    /**
     * One hologram tree and its interaction state: surface, context, hover and press, per-player cursors and held
     * items, and last presser. One for shared holograms, one per player otherwise.
     */
    public final class View {
        private final UUID viewer;
        private final DOMContext ctx;
        private final CTMLSurface surface;
        private final CTMLStates states = new CTMLStates();
        private final Map<UUID, TextDisplay> cursors = new HashMap<>();
        private final Map<UUID, CTMLHold> holds = new HashMap<>();
        private final Map<UUID, Integer> lastClick = new HashMap<>();
        private DOMTreeElement hovered;
        private int releaseAt = -1;
        private UUID presser;

        private View(UUID viewer, DOMTreeElement tree, DOMContext ctx){
            this.viewer = viewer;
            this.ctx = ctx;
            this.surface = new CTMLSurface(holograms.plugin(), holograms.entityKey(), tree, settings.frame(),
                    viewer == null ? null : List.of(viewer), settings.facing());
        }

        /** Its context; variables and callbacks can change while it stands. */
        public DOMContext context(){ return ctx; }

        /** Its sole viewer if per player, else null. */
        public Player viewer(){
            return viewer == null ? null : holograms.plugin().getServer().getPlayer(viewer);
        }

        /** Last player to click it, or null if none or they left. */
        public Player presser(){
            return presser == null ? null : holograms.plugin().getServer().getPlayer(presser);
        }

        private void place(){
            Vector facing = location.getDirection().normalize();
            Vector along = facing.clone().multiply(-1); // the way someone reading it looks
            double yaw = Math.toRadians(location.getYaw() + 180);
            Vector fallbackRight = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
            surface.place(location.getWorld(), location.toVector(), along, fallbackRight, settings.roll());
            removeCursors(); // they were turned to face the old plane
            if (surface.layout() == null) surface.relayout();
        }

        private void tick(int now){
            surface.refresh();
            if (!interactive) return;

            // every player who sees it and looks at it gets their cursor moved and what they carry moved
            // along, and the nearest of them is who hover follows
            Player nearest = null;
            double[] nearestPoint = null;
            double best = Double.MAX_VALUE;
            Set<UUID> looking = new HashSet<>();
            double near = CTMLHolograms.REACH + Math.max(settings.frame().widthBlocks(), settings.frame().heightBlocks());
            for (Player player : location.getWorld().getPlayers()) {
                if (viewer != null && !viewer.equals(player.getUniqueId())) continue;
                if (player.getLocation().distanceSquared(location) > near * near) continue;
                double[] hit = surface.hit(player.getEyeLocation().toVector(), player.getEyeLocation().getDirection());
                if (hit == null || hit[2] > CTMLHolograms.REACH) continue;
                double[] point = surface.toLayout(hit[0], hit[1]);
                if (point == null) continue;
                looking.add(player.getUniqueId());
                moveCursor(player, hit[0], hit[1]);
                CTMLHold hold = holds.get(player.getUniqueId());
                if (hold != null) hold.follow(holograms.plugin(), player, ctx, point[0], point[1]);
                if (hit[2] < best) {
                    best = hit[2];
                    nearest = player;
                    nearestPoint = point;
                }
            }
            for (UUID gone : Set.copyOf(cursors.keySet())) {
                if (looking.contains(gone)) continue;
                TextDisplay cursor = cursors.remove(gone);
                if (cursor.isValid()) cursor.remove();
            }

            if (releaseAt >= 0 && now >= releaseAt && holds.isEmpty()) {
                releaseAt = -1;
                states.release();
            }
            CTMLLayout.Box layout = surface.layout();
            List<CTMLLayout.Box> under = nearestPoint == null || layout == null
                    ? List.of() : CTMLFocus.path(layout, nearestPoint[0], nearestPoint[1]);
            states.cursor(under);

            DOMTreeElement over = CTMLEvents.at(under, ctx);
            if (over != hovered) {
                hovered = over;
                Player by = nearest;
                CTMLClicks.fire(holograms.plugin(), by, () -> CTMLEvents.hover(ctx, over));
                if (over != null && nearest != null) {
                    nearest.playSound(nearest.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.MASTER, 0.15f, 2.0f);
                }
            }
        }

        private void moveCursor(Player player, double u, double v){
            TextDisplay cursor = cursors.get(player.getUniqueId());
            if (cursor == null || !cursor.isValid()) {
                cursor = surface.spawnMarker(player, CURSOR_GLYPH);
                cursors.put(player.getUniqueId(), cursor);
            }
            surface.moveMarker(cursor, player.getEyeLocation().toVector(), u, v);
        }

        private void removeCursors(){
            for (TextDisplay cursor : cursors.values()) if (cursor.isValid()) cursor.remove();
            cursors.clear();
        }

        private double[] lookedAt(Player player, double reach){
            if (player.getWorld() != surface.world()) return null;
            double[] hit = surface.hit(player.getEyeLocation().toVector(), player.getEyeLocation().getDirection());
            if (hit == null || hit[2] > reach) return null;
            double[] point = surface.toLayout(hit[0], hit[1]);
            return point == null ? null : new double[]{ point[0], point[1], hit[2] };
        }

        private void click(Player player, int button, int now){
            Integer last = lastClick.get(player.getUniqueId());
            if (last != null && now - last < CLICK_DEBOUNCE_TICKS) return;
            lastClick.put(player.getUniqueId(), now);

            if (holds.remove(player.getUniqueId()) != null) { // the click that puts a carried box or bar down is for nothing else
                if (holds.isEmpty()) states.release();
                CTMLClicks.putDown(player);
                return;
            }
            double[] point = lookedAt(player, CTMLHolograms.REACH);
            if (point == null || surface.layout() == null) return;
            presser = player.getUniqueId();
            lastPresser = presser;
            if (button == CTMLEvents.MouseButton.LEFT) {
                states.press(CTMLFocus.path(surface.layout(), point[0], point[1]));
                releaseAt = now + PRESS_TICKS;
            }
            CTMLHold hold = CTMLClicks.press(holograms.plugin(), player, surface.layout(), ctx, states, button, point[0], point[1]);
            if (hold != null) holds.put(player.getUniqueId(), hold);
        }

        private boolean scroll(Player player, int notches){
            if (notches == 0 || surface.layout() == null) return false;
            double[] point = lookedAt(player, CTMLHolograms.REACH);
            return point != null && CTMLScroll.wheel(surface.layout(), point[0], point[1], 0, -notches);
        }

        private void forget(UUID player){
            lastClick.remove(player);
            holds.remove(player);
            TextDisplay cursor = cursors.remove(player);
            if (cursor != null && cursor.isValid()) cursor.remove();
        }

        private void remove(){
            surface.remove();
            removeCursors();
            holds.clear();
            states.clear(); // nothing on the tree should look hovered or pressed if it is shown again
        }
    }
}
