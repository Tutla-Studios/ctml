package net.tutla.craftytml.client.render;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.fabricmc.fabric.api.event.client.player.ClientHotbarScrollEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * All of this client's holograms by id. Filled by {@link HologramRenderer} or directly via {@link #spawn}.
 *
 * <p>Spawning under an existing id replaces it. Each is seen in its own level only, and all of them are gone once the
 * player leaves the world, so spawn them after joining one.
 *
 * <p>A hologram behind a block or an entity is not clicked through it. Attacking, using and hotbar scrolling only stay
 * away from the game while the crosshair is on a hologram, and scrolling only where there is something to scroll.
 */
public final class CTMLHolograms {
    /** Click reach in blocks. */
    private static final double REACH = 6.0;

    private final Map<String, CTMLHologram> holograms = new LinkedHashMap<>();

    /** The hologram the crosshair is on, or null. */
    private CTMLHologram looked;

    /** The hologram the attack key went down on. It has the crosshair until the key is let go, wherever that goes. */
    private CTMLHologram pressed;

    /** Last frame time, for time-based smooth scrolling. */
    private long drawnAt;

    /** Starts drawing and listening. Called once at startup. */
    public void start(){
        LevelRenderEvents.COLLECT_SUBMITS.register(this::frame);
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);

        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
            if (clicks > 0 && looked != null) {
                pressed = looked;
                looked.press(CTMLEvents.MouseButton.LEFT);
            }
            return pressed != null || looked != null;
        });
        ClientHotbarScrollEvents.ALLOW.register((inventory, from, to, x, y) -> looked == null || !looked.scroll(x, y));

        // the presses themselves are taken in tick, but a held use key goes on using things every few ticks
        UseItemCallback.EVENT.register((player, level, hand) -> use(level));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> use(level));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> use(level));
    }

    /** Places a tree under an id, replacing any hologram already there. */
    public CTMLHologram spawn(String id, CTMLHologram.Place at, DOMTreeElement tree, DOMContext ctx){
        return spawn(id, at, tree, ctx, CTMLHologram.Settings.DEFAULT);
    }

    /** Same, with settings. */
    public CTMLHologram spawn(String id, CTMLHologram.Place at, DOMTreeElement tree, DOMContext ctx,
                              CTMLHologram.Settings settings){
        remove(id);
        CTMLHologram hologram = new CTMLHologram(id, at, tree, ctx, settings);
        holograms.put(id, hologram);
        return hologram;
    }

    /** Attaches a tree to a player under an id, turning to face the camera. */
    public CTMLHologram spawn(String id, Attachment to, DOMTreeElement tree, DOMContext ctx){
        return spawn(id, to, tree, ctx, CTMLHologram.Settings.DEFAULT.withFacing(CTMLHologram.Facing.CAMERA));
    }

    /**
     * Same, with settings. A fixed one keeps facing the way the player looks now. The player only has to be on the
     * server: it is drawn whenever they are near.
     */
    public CTMLHologram spawn(String id, Attachment to, DOMTreeElement tree, DOMContext ctx,
                              CTMLHologram.Settings settings){
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) throw new IllegalStateException("there is no world with players to attach a hologram to");
        if (isGone(client, to)) throw new IllegalArgumentException("that player is not online");
        Player player = client.level.getPlayerByUUID(to.player());
        CTMLHologram.Place at = new CTMLHologram.Place(client.level.dimension(),
                player == null ? Vec3.ZERO : player.position(), player == null ? 0 : player.getYRot(), 0);
        CTMLHologram hologram = spawn(id, at, tree, ctx, settings);
        hologram.attach(to);
        return hologram;
    }

    /** Attaches a standing hologram to a player. Moving it detaches it again. False if the id doesn't exist. */
    public boolean attach(String id, Attachment to){
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) return false;
        hologram.attach(to);
        return true;
    }

    /** Moves a hologram. False if the id doesn't exist. */
    public boolean move(String id, CTMLHologram.Place to){
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) return false;
        hologram.place(to);
        return true;
    }

    /** Moves a hologram and sets its roll. False if the id doesn't exist. */
    public boolean move(String id, CTMLHologram.Place to, double roll){
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) return false;
        hologram.place(to, roll);
        return true;
    }

    /** Removes a hologram. False if the id doesn't exist. */
    public boolean remove(String id){
        CTMLHologram hologram = holograms.remove(id);
        if (hologram == null) return false;
        hologram.forget();
        if (looked == hologram) looked = null;
        // pressed stays, so a button that takes its own hologram down does not leave the key breaking blocks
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

    // ---- the player's hands ----

    /** Presses of the use key, taken before the game sees them: an empty hand clicking the air has no event. */
    private void tick(Minecraft client){
        if (client.level == null) {
            for (CTMLHologram hologram : all()) remove(hologram.id());
            pressed = null;
            return;
        }
        for (CTMLHologram hologram : all()) {
            if (hologram.attachment() != null && isGone(client, hologram.attachment())) remove(hologram.id());
        }
        while (looked != null && client.gui.screen() == null && client.options.keyUse.consumeClick()) {
            looked.press(CTMLEvents.MouseButton.RIGHT);
        }
    }

    /** Whether a hologram's player left the server. One who is only too far away is still in its player list. */
    private static boolean isGone(Minecraft client, Attachment to){
        return client.level.getPlayerByUUID(to.player()) == null
                && (client.getConnection() == null || client.getConnection().getPlayerInfo(to.player()) == null);
    }

    private InteractionResult use(Level level){
        // singleplayer runs the server in here too, and it asks the same listeners
        return level.isClientSide() && looked != null ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    // ---- each frame ----

    private void frame(LevelSubmitContext context){
        long now = System.nanoTime();
        float elapsed = drawnAt == 0 ? 0 : Math.min(0.25f, (now - drawnAt) / 1_000_000_000.0f);
        drawnAt = now;

        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        if (pressed != null && (client.gui.screen() != null || !client.options.keyAttack.isDown())) {
            pressed.release();
            pressed = null;
        }
        if (holograms.isEmpty()) return;

        CameraRenderState camera = context.levelState().cameraRenderState;
        List<CTMLHologram> here = new ArrayList<>();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        for (CTMLHologram hologram : holograms.values()) {
            if (hologram.follow(client, partialTick) && hologram.place().level().equals(client.level.dimension())) here.add(hologram);
        }

        CTMLHologram.Point point = look(client, camera, here);
        for (CTMLHologram hologram : here) {
            // a callback can take any of them down
            if (isStanding(hologram)) hologram.update(elapsed, hologram == looked ? point : null);
        }

        // far to near, so one seen through another is blended under it
        here.removeIf(hologram -> !isStanding(hologram) || !hologram.isVisible(camera));
        here.sort(Comparator.comparingDouble((CTMLHologram hologram) -> hologram.distance(camera)).reversed());
        int order = 1; // the game's own things are at 0
        for (CTMLHologram hologram : here) {
            order = hologram.draw(context.submitNodeCollector(), context.poseStack(), camera, order);
        }
    }

    private boolean isStanding(CTMLHologram hologram){
        return holograms.get(hologram.id()) == hologram;
    }

    /** Works out which hologram the crosshair is on, and where on it. Null if none. */
    private CTMLHologram.Point look(Minecraft client, CameraRenderState camera, List<CTMLHologram> here){
        looked = null;
        if (client.gui.screen() != null || client.player.isSpectator() || client.getCameraEntity() != client.player) {
            return null;
        }
        Vec3 eye = client.player.getEyePosition(camera.cameraEntityPartialTicks);
        Vec3 look = client.player.getViewVector(camera.cameraEntityPartialTicks);

        if (pressed != null) { // held, so past the edges, behind things and out of reach all count
            if (!here.contains(pressed)) return null;
            looked = pressed;
            return pressed.lookedAt(camera, eye, look);
        }

        CTMLHologram.Point nearest = null;
        CTMLHologram on = null;
        for (CTMLHologram hologram : here) {
            if (!hologram.takesClicks(client)) continue;
            CTMLHologram.Point point = hologram.lookedAt(camera, eye, look);
            if (point == null || !hologram.covers(point) || point.distance() > REACH) continue;
            if (nearest != null && point.distance() >= nearest.distance()) continue;
            nearest = point;
            on = hologram;
        }
        if (nearest == null) return null;

        if (client.hitResult instanceof EntityHitResult entity
                && entity.getLocation().distanceTo(eye) < nearest.distance()) return null;
        HitResult block = client.level.clip(new ClipContext(eye, eye.add(look.scale(nearest.distance())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
        if (block.getType() != HitResult.Type.MISS) return null;

        looked = on;
        return nearest;
    }
}
