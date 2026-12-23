package net.tutla.craftytml.client.tums;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.tutla.craftytml.client.CraftytmlClient;
import net.tutla.craftytml.client.demo.DemoIntro;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.CTMLHologram;
import net.tutla.craftytml.client.render.CTMLHolograms;
import net.tutla.craftytml.client.render.CTMLHud;
import net.tutla.craftytml.client.render.CTMLScreen;
import net.tutla.craftytml.client.render.HologramRenderer;
import net.tutla.tums.fabric.FabricPlayer;
import net.tutla.tums.platform.GameThread;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The {@code ctml} effect on a client: screens, huds and holograms that only this player sees. */
public final class FabricCtmlActions extends CtmlActions {
    /** How far in front of the player a hologram with no place goes, as with /ctml hologram. */
    private static final double AHEAD = 3;

    private record Opened(String id, CTMLScreen screen, DOMContext ctx) {}

    private final Map<String, CTMLHud> huds = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> variables = new HashMap<>();
    /** The last screen a script opened, which may be closed by now. */
    private Opened opened;

    private FabricCtmlActions(Path ui){
        super(ui);
    }

    /** Called once from the client's initialiser. Scripts can use the effect once the game has started. */
    public static void install(Path ui){
        FabricCtmlActions actions = new FabricCtmlActions(ui);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("craftytml", "script-huds"),
                graphics -> actions.huds.values().forEach(hud -> hud.extractRenderState(graphics)));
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
        CTMLHologram.Place place = request.kind() == UIKind.HOLOGRAM ? place(request.place(), request.turn()) : null;
        DOMTreeElement tree = build(request, Map.of());
        DOMContext ctx = CtmlCallbacks.context(tree, id, request.ui(), () -> {
            LocalPlayer you = Minecraft.getInstance().player;
            return you == null ? null : new FabricPlayer("event_player", you);
        });
        variables(id).forEach(ctx::putVariable);
        switch (request.kind()) {
            case SCREEN -> {
                Minecraft client = Minecraft.getInstance();
                Screen under = client.gui.screen();
                // one script screen replaces another, rather than closing back to it
                if (opened != null && under == opened.screen()) under = opened.screen().getParent();
                opened = new Opened(id, new CTMLScreen(id, tree, under, ctx), ctx);
                client.setScreenAndShow(opened.screen());
            }
            case HUD -> huds.put(id, new CTMLHud(tree, ctx));
            default -> CraftytmlClient.holograms().spawn(id, place, tree, ctx, settings(request.turn(), request.size()));
        }
    }

    @Override
    protected void demo(String id, UIRequest.Place place, UIRequest.Turn turn, UIRequest.Size size){
        if (!DemoIntro.open(new HologramRenderer(place(place, turn), id, settings(turn, size)))) {
            throw new IllegalArgumentException(DemoIntro.INTRO_UI + " is not in the ui folder");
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
        if (kind == UIKind.HUD) huds.remove(id);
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
            case SCREEN -> isOpen() ? List.of(opened.id()) : List.of();
            case HUD -> List.copyOf(huds.keySet());
            default -> CraftytmlClient.holograms().all().stream().map(CTMLHologram::id).toList();
        };
    }

    // ---- variables ----

    @Override
    protected void putVariable(String id, String name, Object value){
        variables.computeIfAbsent(id, i -> new LinkedHashMap<>()).put(name, value);
        for (DOMContext ctx : showing(id)) ctx.putVariable(name, value);
    }

    @Override
    protected void removeVariable(String id, String name){
        Map<String, Object> set = variables.get(id);
        if (set != null) set.remove(name);
        for (DOMContext ctx : showing(id)) ctx.removeVariable(name);
    }

    @Override
    protected Object variable(String id, String name){
        Map<String, Object> set = variables(id);
        if (set.containsKey(name)) return set.get(name);
        for (DOMContext ctx : showing(id)) {
            Object value = ctx.getVariableValue(name);
            if (value != null) return value;
        }
        return null;
    }

    @Override
    protected Map<String, Object> variables(String id){
        return new LinkedHashMap<>(variables.getOrDefault(id, Map.of()));
    }

    /** The contexts of everything showing under an id. */
    private List<DOMContext> showing(String id){
        List<DOMContext> all = new ArrayList<>();
        if (isOpen() && opened.id().equals(id)) all.add(opened.ctx());
        CTMLHud hud = huds.get(id);
        if (hud != null) all.add(hud.getDomCtx());
        CTMLHologram hologram = CraftytmlClient.holograms().get(id);
        if (hologram != null) all.add(hologram.context());
        return all;
    }

    private boolean isOpen(){
        return opened != null && Minecraft.getInstance().gui.screen() == opened.screen();
    }

    // ---- places ----

    private static CTMLHologram.Settings settings(UIRequest.Turn turn, UIRequest.Size size){
        CTMLHologram.Settings settings = CTMLHologram.Settings.DEFAULT
                .withSize(size.width(), size.height(), size.blocksPerPixel());
        if (turn.facing() != null) settings = settings.withFacing(CTMLHologram.Facing.valueOf(turn.facing().toUpperCase()));
        if (turn.roll() != null) settings = settings.withRoll(turn.roll());
        return settings;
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
