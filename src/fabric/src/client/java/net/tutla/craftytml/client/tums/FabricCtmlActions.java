package net.tutla.craftytml.client.tums;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.tutla.craftytml.client.CraftytmlClient;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.demo.DemoIntro;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.Attachment;
import net.tutla.craftytml.client.render.CTMLHologram;
import net.tutla.craftytml.client.render.CTMLHolograms;
import net.tutla.craftytml.client.render.CTMLHud;
import net.tutla.craftytml.client.render.CTMLScreen;
import net.tutla.craftytml.client.render.HologramRenderer;
import net.tutla.tums.platform.GameThread;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** The {@code ctml} effect on a client: screens, huds and holograms that only this player sees. */
public final class FabricCtmlActions extends CtmlActions {
    /** How far in front of the player a hologram with no place goes, as with /ctml hologram. */
    private static final double AHEAD = 3;

    private final ExecutedUIs executed;

    private FabricCtmlActions(Path ui, ExecutedUIs executed){
        super(ui);
        this.executed = executed;
    }

    /** Called once from the client's initialiser. Scripts can use the effect once the game has started. */
    public static void install(Path ui, ExecutedUIs executed){
        FabricCtmlActions actions = new FabricCtmlActions(ui, executed);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("craftytml", "script-huds"),
                graphics -> executed.huds().values().forEach(hud -> hud.extractRenderState(graphics)));
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> CtmlActions.install(actions));
    }

    @Override
    protected void run(Runnable action){
        GameThread.run(Minecraft.getInstance(), action);
    }

    @Override
    protected void check(UIKind kind){
        if (kind == UIKind.WINDOW) {
            throw new IllegalArgumentException("Windows are opened by a server. In the game client, use a screen");
        }
    }

    @Override
    protected void show(UIRequest request){
        String id = request.id();
        if (request.perPlayer()) throw new IllegalArgumentException("Only you see a hologram your client puts up, so it cannot be per_player");
        boolean hologram = request.kind() == UIKind.HOLOGRAM;
        Attachment attachment = hologram ? attachment(request.place()) : null;
        CTMLHologram.Place place = hologram && attachment == null ? place(request.place(), request.turn()) : null;
        DOMTreeElement tree = build(request, Map.of());
        DOMContext ctx = executed.context(id, request.ui(), tree, Map.of());
        switch (request.kind()) {
            case SCREEN -> executed.open(id, tree, ctx);
            case HUD -> executed.huds().put(id, new CTMLHud(tree, ctx));
            default -> {
                CTMLHologram.Settings settings = settings(request.place(), request.turn(), request.size());
                if (attachment != null) CraftytmlClient.holograms().spawn(id, attachment, tree, ctx, settings);
                else CraftytmlClient.holograms().spawn(id, place, tree, ctx, settings);
            }
        }
    }

    @Override
    protected void demo(String id, UIRequest.Place place, UIRequest.Turn turn, UIRequest.Size size){
        Attachment attachment = attachment(place);
        CTMLHologram.Settings settings = settings(place, turn, size);
        if (!DemoIntro.open(attachment != null ? new HologramRenderer(attachment, id, settings)
                : new HologramRenderer(place(place, turn), id, settings))) {
            throw new IllegalArgumentException(DemoIntro.INTRO_UI + " is not in the ui folder");
        }
    }

    @Override
    protected void attach(String id, UIRequest.Place to){
        if (!CraftytmlClient.holograms().attach(id, attachment(to))) {
            throw new IllegalArgumentException("There is no hologram called " + id);
        }
    }

    @Override
    protected void move(String id, UIRequest.Place place, UIRequest.Turn turn){
        CTMLHolograms holograms = CraftytmlClient.holograms();
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) throw new IllegalArgumentException("There is no hologram called " + id);
        CTMLHologram.Place to = place(place, turn);
        to = new CTMLHologram.Place(to.level(), to.center(), place.yaw() == null ? hologram.place().yaw() : to.yaw(),
                turn.pitch() == null ? hologram.place().pitch() : to.pitch());
        if (turn.roll() != null) holograms.move(id, to, turn.roll());
        else holograms.move(id, to);
    }

    @Override
    protected void remove(UIKind kind, String id){
        check(kind);
        if (kind == UIKind.HUD) executed.huds().remove(id);
        else CraftytmlClient.holograms().remove(id);
    }

    @Override
    protected void close(UIKind kind, Object player){
        check(kind);
        if (Minecraft.getInstance().gui.screen() instanceof CTMLScreen screen) screen.onClose();
    }

    @Override
    protected List<String> list(UIKind kind){
        check(kind);
        return switch (kind) {
            case SCREEN -> executed.open() != null ? List.of(executed.open()) : List.of();
            case HUD -> List.copyOf(executed.huds().keySet());
            default -> CraftytmlClient.holograms().all().stream().map(CTMLHologram::id).toList();
        };
    }

    // ---- variables ----

    @Override
    protected void putVariable(String id, String name, Object value){
        executed.putVariable(id, name, value);
    }

    @Override
    protected void removeVariable(String id, String name){
        executed.removeVariable(id, name);
    }

    @Override
    protected Object variable(String id, String name){
        return executed.variable(id, name);
    }

    @Override
    protected Map<String, Object> variables(String id){
        return executed.variables(id);
    }

    // ---- places ----

    /** One on a player turns to face you unless the script says otherwise. */
    private static CTMLHologram.Settings settings(UIRequest.Place place, UIRequest.Turn turn, UIRequest.Size size){
        CTMLHologram.Settings settings = CTMLHologram.Settings.DEFAULT
                .withSize(size.width(), size.height(), size.blocksPerPixel());
        if (place != null && place.isAttached()) settings = settings.withFacing(CTMLHologram.Facing.CAMERA);
        if (turn.facing() != null) settings = settings.withFacing(CTMLHologram.Facing.valueOf(turn.facing().toUpperCase()));
        if (turn.roll() != null) settings = settings.withRoll(turn.roll());
        return settings;
    }

    /** The player a hologram is attached to, or null if it stands somewhere. */
    private static Attachment attachment(UIRequest.Place place){
        if (place == null || !place.isAttached()) return null;
        if (place.player() instanceof Player player) return new Attachment(player.getUUID(), place.up());
        // one too far away to see is known by name
        String name = String.valueOf(place.player());
        LocalPlayer you = Minecraft.getInstance().player;
        PlayerInfo listed = you == null ? null : you.connection.getPlayerInfo(name);
        if (listed == null) throw new IllegalArgumentException("No player called " + name + " is online");
        return new Attachment(listed.getProfile().id(), place.up());
    }

    /** Coordinates in the world the player is in, or in front of them if there are none, facing them. */
    private static CTMLHologram.Place place(UIRequest.Place place, UIRequest.Turn turn){
        LocalPlayer you = Minecraft.getInstance().player;
        if (you == null) throw new IllegalArgumentException("You are not in a world for a hologram to stand in");
        if (place != null && place.player() != null) {
            throw new IllegalArgumentException("A client puts holograms in front of you: leave the player out, or give coordinates");
        }
        if (place != null && place.world() != null) {
            throw new IllegalArgumentException("A client only puts holograms in the world you are in: leave world out");
        }
        float pitch = turn.pitch() == null ? 0 : turn.pitch().floatValue();
        if (place == null) {
            Vec3 at = you.getEyePosition().add(you.getLookAngle().scale(AHEAD));
            return new CTMLHologram.Place(you.level().dimension(), at, you.getYRot() + 180, pitch);
        }
        float yaw = place.yaw() == null ? 0 : place.yaw().floatValue();
        return new CTMLHologram.Place(you.level().dimension(), new Vec3(place.x(), place.y(), place.z()), yaw, pitch);
    }
}
