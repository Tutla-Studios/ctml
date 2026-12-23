package net.tutla.craftytml.paper.tums;

import net.tutla.craftytml.client.demo.DemoIntro;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.Attachment;
import net.tutla.craftytml.client.tums.CtmlActions;
import net.tutla.craftytml.client.tums.UIKind;
import net.tutla.craftytml.client.tums.UIRequest;
import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.command.Args;
import net.tutla.craftytml.paper.command.ExecutedUIs;
import net.tutla.craftytml.paper.render.CTMLHologram;
import net.tutla.craftytml.paper.render.CTMLHolograms;
import net.tutla.craftytml.paper.render.CTMLSurface;
import net.tutla.craftytml.paper.render.CTMLWindow;
import net.tutla.craftytml.paper.render.HologramRenderer;
import net.tutla.tums.platform.GameThread;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** The {@code ctml} effect on a server: windows and holograms, sharing their variables with {@code /ctml}. */
public final class PaperCtmlActions extends CtmlActions {
    private final Plugin plugin;
    private final ExecutedUIs executed;

    public PaperCtmlActions(Plugin plugin, Path ui, ExecutedUIs executed){
        super(ui);
        this.plugin = plugin;
        this.executed = executed;
    }

    @Override
    protected void run(Runnable action){
        if (!plugin.isEnabled()) throw new IllegalStateException("The server is stopping");
        GameThread.run(task -> Bukkit.getScheduler().runTask(plugin, task), action);
    }

    @Override
    protected void check(UIKind kind){
        if (kind == UIKind.SCREEN || kind == UIKind.HUD) {
            throw new IllegalArgumentException("A server cannot open a " + kind.word() + ". Use a window or a hologram");
        }
    }

    @Override
    protected void show(UIRequest request){
        if (request.kind() == UIKind.WINDOW) window(request);
        else hologram(request);
    }

    private void window(UIRequest request){
        if (request.player() == null) throw new IllegalArgumentException("Say who the window is for: to event_player");
        Player player = player(request.player());
        DOMTreeElement tree = build(request, Map.of("player", player));
        CTMLWindow.Position position = request.offset() == null ? CTMLWindow.Position.AHEAD
                : new CTMLWindow.Position(request.offset().right(), request.offset().up());
        CraftytmlPaper.windows().open(player, request.id(), tree, executed.context(request.id(), request.ui(), tree, () -> player, Map.of()),
                frame(request.size()), position);
    }

    private void hologram(UIRequest request){
        CTMLHolograms holograms = CraftytmlPaper.holograms();
        String id = request.id();
        Attachment attachment = attachment(request.place());
        Location at = attachment == null ? location(request.place(), request.turn()) : null;
        CTMLHologram.Settings settings = settings(request.place(), request.turn(), request.size());
        if (request.perPlayer()) {
            if (!rebuilds(request)) {
                throw new IllegalArgumentException(request.ui() + " has no file to build each player's own from, so it cannot be per_player");
            }
            build(request, Map.of()); // a mistake in it stops the script now, not once a player comes near
            Function<Player, CTMLHologram.Content> factory = viewer -> {
                DOMTreeElement tree = build(request, Map.of("player", viewer));
                UUID own = viewer.getUniqueId();
                return new CTMLHologram.Content(tree, executed.context(id, request.ui(), tree, () -> Bukkit.getPlayer(own), Map.of()));
            };
            if (attachment != null) holograms.spawn(id, attachment, factory, settings);
            else holograms.spawn(id, at, factory, settings);
            return;
        }
        DOMTreeElement tree = build(request, Map.of());
        DOMContext ctx = executed.context(id, request.ui(), tree, () -> {
            CTMLHologram standing = holograms.get(id);
            return standing == null ? null : standing.presser();
        }, Map.of());
        if (attachment != null) holograms.spawn(id, attachment, tree, ctx, settings);
        else holograms.spawn(id, at, tree, ctx, settings);
    }

    @Override
    protected void demo(String id, UIRequest.Place place, UIRequest.Turn turn, UIRequest.Size size){
        Attachment attachment = attachment(place);
        CTMLHologram.Settings settings = settings(place, turn, size);
        if (!DemoIntro.open(attachment != null ? new HologramRenderer(attachment, id, settings)
                : new HologramRenderer(location(place, turn), id, settings))) {
            throw new IllegalArgumentException(DemoIntro.INTRO_UI + " is not in the ui folder");
        }
    }

    @Override
    protected void attach(String id, UIRequest.Place to){
        if (!CraftytmlPaper.holograms().attach(id, attachment(to))) {
            throw new IllegalArgumentException("There is no hologram called " + id);
        }
    }

    @Override
    protected void move(String id, UIRequest.Place place, UIRequest.Turn turn){
        CTMLHolograms holograms = CraftytmlPaper.holograms();
        CTMLHologram hologram = holograms.get(id);
        if (hologram == null) throw new IllegalArgumentException("There is no hologram called " + id);
        Location was = hologram.location(), at = location(place, turn);
        if (place.player() == null) {
            if (place.world() == null) at.setWorld(was.getWorld());
            if (place.yaw() == null) at.setYaw(was.getYaw());
        }
        if (turn.pitch() == null) at.setPitch(was.getPitch());
        if (turn.roll() != null) holograms.move(id, at, turn.roll());
        else holograms.move(id, at);
    }

    @Override
    protected void remove(UIKind kind, String id){
        check(kind);
        CraftytmlPaper.holograms().remove(id);
    }

    @Override
    protected void close(UIKind kind, Object player){
        check(kind);
        CraftytmlPaper.windows().close(player(player));
    }

    @Override
    protected List<String> list(UIKind kind){
        check(kind);
        if (kind == UIKind.HOLOGRAM) return Args.hologramIds();
        return CraftytmlPaper.windows().all().stream().map(CTMLWindow::name).distinct().toList();
    }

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
        Map<String, Object> all = executed.variables(id);
        return all == null ? Map.of() : all;
    }

    // ---- places and players ----

    /** A frame of that size, as far from the eyes as any other. */
    private static CTMLWindow.Frame frame(UIRequest.Size size){
        return new CTMLWindow.Frame(size.width(), size.height(), size.blocksPerPixel(), CTMLWindow.Frame.DEFAULT.distance());
    }

    /** One on a player turns to face each viewer unless the script says otherwise. */
    private static CTMLHologram.Settings settings(UIRequest.Place place, UIRequest.Turn turn, UIRequest.Size size){
        CTMLHologram.Settings settings = CTMLHologram.Settings.DEFAULT.withFrame(frame(size));
        if (place != null && place.isAttached()) settings = settings.withFacing(CTMLSurface.Facing.CAMERA);
        if (turn.facing() != null) settings = settings.withFacing(CTMLSurface.Facing.valueOf(turn.facing().toUpperCase()));
        if (turn.roll() != null) settings = settings.withRoll(turn.roll());
        return settings;
    }

    /** The player a hologram is attached to, or null if it stands somewhere. */
    private static Attachment attachment(UIRequest.Place place){
        if (place == null || !place.isAttached()) return null;
        return new Attachment(player(place.player()).getUniqueId(), place.up());
    }

    /** Coordinates in the first world unless another is named, or three blocks in front of a player, facing them. */
    private static Location location(UIRequest.Place place, UIRequest.Turn turn){
        if (place == null) throw new IllegalArgumentException("Say where the hologram goes: at x, y, z, at event_player or attach to event_player");
        Location at;
        if (place.player() != null) {
            at = Args.place(player(place.player()), new String[0], new int[]{ 0 }, "");
        } else {
            World world = place.world() == null ? Bukkit.getWorlds().getFirst() : Bukkit.getWorld(place.world());
            if (world == null) throw new IllegalArgumentException("There is no world called " + place.world());
            at = new Location(world, place.x(), place.y(), place.z());
            if (place.yaw() != null) at.setYaw(place.yaw().floatValue());
        }
        if (turn.pitch() != null) at.setPitch(turn.pitch().floatValue());
        return at;
    }

    /** The player as the server has them now: one who left and came back is another object. */
    private static Player player(Object target){
        Player player = target instanceof Player known ? Bukkit.getPlayer(known.getUniqueId())
                : target instanceof String name ? Bukkit.getPlayerExact(name) : null;
        if (player != null) return player;
        String name = target instanceof Player known ? known.getName() : String.valueOf(target);
        throw new IllegalArgumentException("No player called " + name + " is online");
    }
}
