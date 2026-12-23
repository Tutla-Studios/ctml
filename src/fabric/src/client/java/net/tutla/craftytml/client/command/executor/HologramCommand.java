package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.tutla.craftytml.client.CraftytmlClient;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;
import net.tutla.craftytml.client.demo.DemoIntro;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.Attachment;
import net.tutla.craftytml.client.render.CTMLHologram;
import net.tutla.craftytml.client.render.CTMLHolograms;
import net.tutla.craftytml.client.render.HologramRenderer;
import net.tutla.craftytml.client.render.UIRegistry;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

/** {@code /ctml hologram create|open|demo|attach|move|remove|list}: uis in the world that only this player sees. */
public final class HologramCommand extends Subcommand {
    private static final String CREATE = "/ctml hologram create <id> [x y z] [yaw] [--options] [json] <ctml>";
    private static final String OPEN = "/ctml hologram open <id> <ui> [x y z] [yaw] [--options]";
    private static final String DEMO = "/ctml hologram demo [id] [x y z] [yaw] [--options]";
    private static final String MOVE = "/ctml hologram move <id> [x y z] [yaw] [--pitch=] [--roll=]";
    private static final String ATTACH = "/ctml hologram attach <id> [player] [--up=]";
    private static final String REMOVE = "/ctml hologram remove <id>";
    private static final String LIST = "/ctml hologram list";
    private static final List<String> ACTIONS = List.of("create", "open", "demo", "attach", "move", "remove", "list");
    private static final List<String> YAWS = List.of("0", "90", "180", "-90");
    private static final List<String> OPTIONS = List.of("--face=fixed", "--face=vertical", "--face=camera",
            "--pitch=", "--roll=", "--size=", "--scale=", "--attach=", "--up=");
    /** How far in front of you one with no coordinates goes. */
    private static final double AHEAD = 3;

    /** Parsed --options, null if not given. */
    private static final class Options {
        CTMLHologram.Facing facing;
        Double pitch, roll, scale, up;
        int[] size;
        PlayerInfo on;

        CTMLHologram.Settings settings(){
            CTMLHologram.Settings usual = CTMLHologram.Settings.DEFAULT, settings = usual;
            if (on != null) settings = settings.withFacing(CTMLHologram.Facing.CAMERA);
            if (facing != null) settings = settings.withFacing(facing);
            if (roll != null) settings = settings.withRoll(roll);
            return settings.withSize(size == null ? usual.width() : size[0], size == null ? usual.height() : size[1],
                    usual.blocksPerPixel() * (scale == null ? 1 : scale));
        }

        Attachment attachment(PlayerInfo to){
            return new Attachment(to.getProfile().id(), up == null ? 0 : up);
        }
    }

    /** Where one goes: standing at a place, or attached to a player if that is not null. */
    private record Spot(CTMLHologram.Place at, Attachment on) {}

    private final Path ui;
    private final ExecutedUIs executed;

    public HologramCommand(Path ui, ExecutedUIs executed){
        super("hologram", "/ctml hologram create|open|demo|attach|move|remove|list <id> [x y z] [yaw] [--options] ...",
                "Stands a ui in the world that only you see.",
                "create <id> [x y z] [yaw] [--options] [json] <ctml>: ctml written into the command, with callbacks like execute's.",
                "open <id> <ui> [x y z] [yaw] [--options]: a registered ui.",
                "demo [id] [x y z] [yaw] [--options]: the intro and the demo, with all their callbacks, under the id demo unless named.",
                "move <id> [x y z] [yaw] [--pitch=] [--roll=], remove <id>, and list.",
                "attach <id> [player] [--up=]: one already up goes along above that player, or you; move takes it off again.",
                "--attach=<player> on create, open and demo does that from the start, instead of a place, and --up=0.5 hangs it higher.",
                "Coordinates take ~ like any command; without them it goes 3 blocks in front of you.",
                "yaw is the way its front faces; without it, it faces you. --pitch= tilts it and --roll= rolls it, in degrees.",
                "--face=camera turns it to face you, --face=vertical only about the upright, --face=fixed keeps it still.",
                "--size=480x270 lays it out in that many pixels instead of 320x180, and --scale=2 draws them twice as large.",
                "Look at it from within 6 blocks to click it.",
                "variable and callback reach it by its id.",
                "Holograms are gone once you leave the world.");
        this.ui = ui;
        this.executed = executed;
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length < 2) throw usage("Say what to do with a hologram.");
        Options options = new Options();
        args = withoutOptions(sender, args, options);
        String action = args.length < 2 ? "" : args[1].toLowerCase();
        String form = switch (action) {
            case "create" -> CREATE;
            case "open" -> OPEN;
            case "attach" -> ATTACH;
            case "move" -> MOVE;
            case "remove" -> REMOVE;
            default -> null;
        };
        if (form != null && args.length < 3) throw usage("Give the hologram an id.", form);
        switch (action) {
            case "create" -> create(sender, args, options);
            case "open" -> open(sender, args, options);
            case "demo" -> demo(sender, args, options);
            case "attach" -> attach(sender, args, options);
            case "move" -> move(sender, args, options);
            case "remove" -> {
                if (args.length > 3) throw usage("remove takes only the id.", REMOVE);
                if (!CraftytmlClient.holograms().remove(args[2])) throw missing(args[2]);
                Reply.done(sender, "Removed hologram " + args[2] + ".");
            }
            case "list" -> {
                if (args.length > 2) throw usage("list takes nothing more.", LIST);
                if (CraftytmlClient.holograms().all().isEmpty()) throw new IllegalArgumentException("No holograms are standing.");
                list(sender);
            }
            default -> throw usage((action.isEmpty() ? "That" : args[1]) + " is not create, open, demo, attach, move, remove or list.");
        }
    }

    private static IllegalArgumentException missing(String id){
        return new IllegalArgumentException("There is no hologram called " + id + ".");
    }

    // ---- reading the arguments ----

    /** Strips --options from args into options. Only words before the json or ctml count. */
    private static String[] withoutOptions(FabricClientCommandSource sender, String[] args, Options options){
        List<String> plain = new ArrayList<>();
        boolean markup = false;
        for (String arg : args) {
            markup |= CommandText.isMarkup(arg);
            if (markup || !arg.startsWith("--")) {
                plain.add(arg);
                continue;
            }
            int equals = arg.indexOf('=');
            String name = arg.substring(2, equals < 0 ? arg.length() : equals).toLowerCase();
            String value = equals < 0 ? "" : arg.substring(equals + 1);
            switch (name) {
                case "face" -> {
                    try {
                        options.facing = CTMLHologram.Facing.valueOf(value.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException("--face is fixed, vertical or camera, not " + value + ".");
                    }
                }
                case "pitch" -> options.pitch = number(name, value, "a number of degrees", "15");
                case "roll" -> options.roll = number(name, value, "a number of degrees", "15");
                case "up" -> options.up = number(name, value, "a number of blocks", "0.5");
                case "scale" -> {
                    options.scale = number(name, value, "a number more than 0", "2");
                    if (options.scale <= 0) throw new IllegalArgumentException("--scale takes a number more than 0, like --scale=2.");
                }
                case "size" -> {
                    Matcher size = CommandText.SIZE.matcher(value.toLowerCase());
                    if (!size.matches()) {
                        throw new IllegalArgumentException("--size takes a width and a height in pixels, like --size=480x270.");
                    }
                    options.size = new int[]{ Integer.parseInt(size.group(1)), Integer.parseInt(size.group(2)) };
                }
                case "attach" -> {
                    if (value.isEmpty()) throw new IllegalArgumentException("--attach takes a player, like --attach=Steve.");
                    options.on = player(sender, value);
                }
                case "per-player", "shared" -> throw new IllegalArgumentException(
                        "Only you see a hologram your client puts up, so there is no --" + name + ".");
                default -> throw new IllegalArgumentException(arg
                        + " is not an option. They are --face=, --pitch=, --roll=, --size=, --scale=, --attach= and --up=.");
            }
        }
        if (options.on != null && options.pitch != null) {
            throw new IllegalArgumentException("--pitch goes with a place, not with --attach.");
        }
        return plain.toArray(String[]::new);
    }

    private static double number(String option, String value, String what, String example){
        if (!CommandText.NUMBER.matcher(value).matches()) {
            throw new IllegalArgumentException("--" + option + " takes " + what + ", like --" + option + "=" + example + ".");
        }
        return Double.parseDouble(value);
    }

    /** A player on the server, who can be too far away to see. */
    private static PlayerInfo player(FabricClientCommandSource sender, String name){
        PlayerInfo listed = sender.getPlayer().connection.getPlayerInfo(name);
        if (listed == null) throw new IllegalArgumentException("No player called " + name + " is online.");
        return listed;
    }

    private static Spot spot(FabricClientCommandSource sender, String[] args, int[] next, String form, Options options){
        if (options.on != null) {
            if (next[0] < args.length && CommandText.COORDINATE.matcher(args[next[0]]).matches()) {
                throw usage("--attach takes the place of coordinates and a yaw: leave one of them out.", form);
            }
            return new Spot(null, options.attachment(options.on));
        }
        if (options.up != null) {
            throw usage("--up goes with --attach=<player>. To stand it higher, give its coordinates.", form);
        }
        return new Spot(place(sender.getPlayer(), args, next, options), null);
    }

    /**
     * Reads a place from args at next[0], advancing it: three coordinates (number or ~) then a yaw, each optional.
     * Defaults to in front of you, facing you.
     */
    private static CTMLHologram.Place place(LocalPlayer you, String[] args, int[] next, Options options){
        int i = next[0];
        Vec3 eye = you.getEyePosition(), at = eye.add(you.getLookAngle().scale(AHEAD));
        if (args.length >= i + 3 && CommandText.COORDINATE.matcher(args[i]).matches()
                && CommandText.COORDINATE.matcher(args[i + 1]).matches() && CommandText.COORDINATE.matcher(args[i + 2]).matches()) {
            at = new Vec3(CommandText.coordinate(args[i], you.getX()), CommandText.coordinate(args[i + 1], you.getY()),
                    CommandText.coordinate(args[i + 2], you.getZ()));
            i += 3;
        }
        float yaw;
        if (i < args.length && CommandText.NUMBER.matcher(args[i]).matches()) {
            yaw = Float.parseFloat(args[i++]);
        } else {
            // turned to face you, across the ground
            Vec3 towards = eye.subtract(at);
            yaw = towards.horizontalDistanceSqr() > 1e-4 ? (float) Math.toDegrees(Math.atan2(-towards.x, towards.z)) : 0;
        }
        next[0] = i;
        return new CTMLHologram.Place(you.level().dimension(), at, yaw, options.pitch == null ? 0 : options.pitch.floatValue());
    }

    // ---- the actions ----

    private void create(FabricClientCommandSource sender, String[] args, Options options){
        int[] next = { 3 };
        Spot spot = spot(sender, args, next, CREATE, options);
        CommandText.Markup markup = CommandText.markup(CommandText.rest(args, next[0]));
        if (markup.ctml().isEmpty()) throw usage("There is no ctml to stand there.", CREATE);
        stand(sender, args[2], spot, ExecuteCommand.build(sender, markup.ctml()), null, options, markup.callbacks());
    }

    private void open(FabricClientCommandSource sender, String[] args, Options options){
        if (args.length < 4) throw usage("Name the registered ui to stand there.", OPEN);
        DOMTreeElement tree = UIRegistry.getUIFromName(args[3]);
        if (tree == null) {
            throw new IllegalArgumentException("No ui called " + args[3] + " is registered. /ctml list registered names the ones that are.");
        }
        int[] next = { 4 };
        Spot spot = spot(sender, args, next, OPEN, options);
        if (next[0] < args.length) throw usage("open takes only a ui, a place, a yaw and options.", OPEN);
        stand(sender, args[2], spot, tree, args[3], options, Map.of());
    }

    private void demo(FabricClientCommandSource sender, String[] args, Options options){
        int[] next = { 2 };
        String id = "demo";
        if (args.length > 2 && !CommandText.COORDINATE.matcher(args[2]).matches()) {
            id = args[2];
            next[0] = 3;
        }
        Spot spot = spot(sender, args, next, DEMO, options);
        if (next[0] < args.length) throw usage("demo takes only an id, a place, a yaw and options.", DEMO);
        boolean replacing = CraftytmlClient.holograms().get(id) != null;
        if (!DemoIntro.open(spot.on() != null ? new HologramRenderer(spot.on(), id, options.settings())
                : new HologramRenderer(spot.at(), id, options.settings()))) throw DemoCommand.missing(ui);
        said(sender, replacing, CraftytmlClient.holograms().get(id));
    }

    private void stand(FabricClientCommandSource sender, String id, Spot spot, DOMTreeElement tree, String from,
                       Options options, Map<String, String> callbacks){
        CTMLHolograms holograms = CraftytmlClient.holograms();
        boolean replacing = holograms.get(id) != null;
        DOMContext ctx = executed.context(id, from, tree, callbacks);
        said(sender, replacing, spot.on() != null ? holograms.spawn(id, spot.on(), tree, ctx, options.settings())
                : holograms.spawn(id, spot.at(), tree, ctx, options.settings()));
    }

    private static void said(FabricClientCommandSource sender, boolean replacing, CTMLHologram hologram){
        Reply.done(sender, (replacing ? "Replaced hologram " : "Put up hologram ") + hologram.id() + " "
                + (hologram.attachment() != null ? "" : "at ") + describe(sender, hologram) + ".");
    }

    private static void attach(FabricClientCommandSource sender, String[] args, Options options){
        if (args.length > 4) throw usage("attach takes only an id, a player and --up=.", ATTACH);
        if (options.facing != null || options.pitch != null || options.roll != null || options.size != null
                || options.scale != null || options.on != null) {
            throw usage("attach takes no option but --up=: the rest is set when a hologram is put up.", ATTACH);
        }
        PlayerInfo to = player(sender, args.length == 4 ? args[3] : sender.getPlayer().getName().getString());
        if (!CraftytmlClient.holograms().attach(args[2], options.attachment(to))) throw missing(args[2]);
        Reply.done(sender, "Attached hologram " + args[2] + " to " + to.getProfile().name() + ".");
    }

    private static void move(FabricClientCommandSource sender, String[] args, Options options){
        CTMLHolograms holograms = CraftytmlClient.holograms();
        String id = args[2];
        if (holograms.get(id) == null) throw missing(id);
        if (options.facing != null || options.size != null || options.scale != null) {
            throw usage("Which way a hologram faces and its size are set when it is put up: "
                    + "put it up again under the same id to change them.", MOVE);
        }
        if (options.on != null || options.up != null) {
            throw usage("move stands it somewhere. To put it on a player, attach it.", ATTACH);
        }
        int[] next = { 3 };
        CTMLHologram.Place at = place(sender.getPlayer(), args, next, options);
        if (next[0] < args.length) throw usage("move takes only a place, a yaw, a pitch and a roll.", MOVE);
        if (options.roll != null) holograms.move(id, at, options.roll);
        else holograms.move(id, at);
        Reply.done(sender, "Moved hologram " + id + " to " + describe(sender, holograms.get(id)) + ".");
    }

    /** Lists holograms with their places. Also used by /ctml list running. */
    static void list(FabricClientCommandSource sender){
        List<CTMLHologram> standing = CraftytmlClient.holograms().all();
        Reply.heading(sender, "Holograms (" + standing.size() + "):");
        for (CTMLHologram hologram : standing) Reply.entry(sender, hologram.id(), " - ", describe(sender, hologram));
    }

    /** A hologram's place or player, pitch and roll if set, facing, and size if not the usual. */
    private static String describe(FabricClientCommandSource sender, CTMLHologram hologram){
        CTMLHologram.Settings settings = hologram.settings(), usual = CTMLHologram.Settings.DEFAULT;
        CTMLHologram.Place at = hologram.place();
        StringBuilder out = new StringBuilder();
        if (hologram.attachment() != null) {
            PlayerInfo on = sender.getPlayer().connection.getPlayerInfo(hologram.attachment().player());
            out.append("on ").append(on == null ? hologram.attachment().player() : on.getProfile().name());
        } else {
            out.append(at.level().identifier().getPath()).append(String.format(" %.1f %.1f %.1f, facing %.0f",
                    at.center().x, at.center().y, at.center().z, at.yaw()));
            if (at.pitch() != 0) out.append(String.format(", pitch %.0f", at.pitch()));
        }
        if (settings.roll() != 0) out.append(String.format(", roll %.0f", settings.roll()));
        if (settings.facing() == CTMLHologram.Facing.CAMERA) out.append(", turning to face you");
        if (settings.facing() == CTMLHologram.Facing.VERTICAL) out.append(", turning to face you upright");
        if (settings.width() != usual.width() || settings.height() != usual.height()) {
            out.append(", ").append(settings.width()).append("x").append(settings.height()).append(" pixels");
        }
        if (settings.blocksPerPixel() != usual.blocksPerPixel()) {
            out.append(String.format(", scale %.2f", settings.blocksPerPixel() / usual.blocksPerPixel()));
        }
        return out.toString();
    }

    // ---- tab completion ----

    /** Completes the action, id, place, yaw, and for create the json and ctml. */
    @Override
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        String typed = args[args.length - 1], action = args[1].toLowerCase();
        ClientPacketListener connection = sender.getClient().getConnection();
        List<String> players = connection == null ? List.of() : connection.getOnlinePlayers().stream()
                .map(player -> player.getProfile().name()).sorted().toList();
        if (args.length > 2 && typed.startsWith("-")) {
            if (typed.startsWith("--attach=")) {
                return CommandText.matching(players.stream().map(name -> "--attach=" + name).toList(), typed);
            }
            return CommandText.matching(switch (action) {
                case "move" -> List.of("--pitch=", "--roll=");
                case "attach" -> List.of("--up=");
                default -> OPTIONS;
            }, typed);
        }
        // the options already written take no part in where the rest of the arguments fall
        args = CommandText.withoutOptions(args);
        int at = args.length - 1;
        if (at == 1) return CommandText.matching(ACTIONS, typed);
        if (at == 2 && !action.equals("demo")) {
            return action.equals("list") ? List.of() : CommandText.matching(
                    CraftytmlClient.holograms().all().stream().map(CTMLHologram::id).toList(), typed);
        }
        if (action.equals("attach")) return at == 3 ? CommandText.matching(players, typed) : List.of();
        if (action.equals("remove") || action.equals("list")) return List.of();
        if (action.equals("open") && at == 3) return CommandText.matching(List.copyOf(UIRegistry.getAllNames()), typed);

        // a place is three coordinates, then a yaw
        int from = action.equals("open") ? 4 : action.equals("demo") && (at == 2
                || CommandText.COORDINATE.matcher(args[2]).matches()) ? 2 : 3;
        int placed = 0;
        while (from + placed < at && placed < 3 && CommandText.COORDINATE.matcher(args[from + placed]).matches()) placed++;
        List<String> options = new ArrayList<>();
        if (action.equals("demo") && at == 2) options.add("demo");
        if (placed < 3 && at == from + placed) options.add("~");
        if (at == from + placed && (placed == 0 || placed == 3)) options.addAll(YAWS);
        if (action.equals("create") && (placed == 0 || placed == 3)) {
            options.add("{\"callback\":\"/command\"}");
            options.add("<ctml");
        }
        return CommandText.matching(options, typed);
    }
}
