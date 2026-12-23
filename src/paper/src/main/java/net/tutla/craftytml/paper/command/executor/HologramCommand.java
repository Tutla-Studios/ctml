package net.tutla.craftytml.paper.command.executor;

import net.tutla.craftytml.client.CTMLAPI;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.demo.DemoIntro;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.Attachment;
import net.tutla.craftytml.client.render.UIRegistry;
import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.command.Args;
import net.tutla.craftytml.paper.command.ExecutedUIs;
import net.tutla.craftytml.paper.command.Reply;
import net.tutla.craftytml.paper.command.Subcommand;
import net.tutla.craftytml.paper.render.CTMLHologram;
import net.tutla.craftytml.paper.render.CTMLHolograms;
import net.tutla.craftytml.paper.render.CTMLSurface;
import net.tutla.craftytml.paper.render.CTMLWindow;
import net.tutla.craftytml.paper.render.HologramRenderer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * {@code /ctml hologram create|open|demo|attach|move|remove|list}: uis in the world for everyone. Locations are read by {@link
 * Args#place}: three coordinates and a yaw, all optional.
 */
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
            "--pitch=", "--roll=", "--size=", "--scale=", "--per-player", "--shared", "--attach=", "--up=");
    private static final List<String> TURNS = List.of("--pitch=", "--roll=");

    /**
     * Parsed --options, null if not given: facing, pitch and roll in degrees, per-player, size, the player to attach to,
     * and how much higher than usual.
     */
    private record Options(CTMLSurface.Facing facing, Double pitch, Double roll, Boolean perPlayer,
                           CTMLWindow.Frame frame, Player on, Double up) {
        static final Options NONE = new Options(null, null, null, null, null, null, null);

        CTMLHologram.Settings settings(){
            CTMLHologram.Settings settings = CTMLHologram.Settings.DEFAULT;
            if (on != null) settings = settings.withFacing(CTMLSurface.Facing.CAMERA);
            if (facing != null) settings = settings.withFacing(facing);
            if (roll != null) settings = settings.withRoll(roll);
            if (perPlayer != null) settings = settings.withPerPlayer(perPlayer);
            if (frame != null) settings = settings.withFrame(frame);
            return settings;
        }

        /** The location with pitch applied, if given. */
        Location turned(Location at){
            if (pitch != null) at.setPitch(pitch.floatValue());
            return at;
        }
    }

    /** Where one goes: standing at a location, or attached to a player if that is not null. */
    private record Spot(Location at, Attachment on) {}

    private final Path ui;
    private final ExecutedUIs executed;

    public HologramCommand(Path ui, ExecutedUIs executed){
        super("hologram", "/ctml hologram create|open|demo|attach|move|remove|list <id> [x y z] [yaw] [--options] ...",
                "Stands a ui in the world for everyone to see.",
                "create <id> [x y z] [yaw] [--options] [json] <ctml>: ctml written into the command, with callbacks like execute's.",
                "open <id> <ui> [x y z] [yaw] [--options]: a registered ui.",
                "demo [id] [x y z] [yaw] [--options]: the intro and the demo, with all their callbacks, under the id demo unless named.",
                "move <id> [x y z] [yaw] [--pitch=] [--roll=], remove <id>, and list.",
                "attach <id> [player] [--up=]: one already up goes along above that player, or you; move takes it off again.",
                "--attach=<player> on create, open and demo does that from the start, instead of a place, and --up=0.5 hangs it higher.",
                "Coordinates take ~ like any command; without them it goes 3 blocks in front of you.",
                "yaw is the way its front faces; without it, it faces you. --pitch= tilts it and --roll= rolls it, in degrees.",
                "--face=camera turns it to face every viewer, --face=vertical only about the upright, --face=fixed keeps it still.",
                "--size=480x270 lays it out in that many pixels instead of 320x180, and --scale=2 draws them twice as large.",
                "--per-player gives each player near it a ui of their own that only they see and use; --shared, the default, is one for everyone.",
                "Anyone looking at it within 6 blocks gets a cursor and can click it; hover follows the nearest of them.",
                "variable and callback reach it by its id.",
                "Holograms are gone after a restart.");
        this.ui = ui;
        this.executed = executed;
    }

    @Override
    public boolean run(CommandSender sender, String[] args){
        if (args.length < 2) return usage(sender, "Say what to do with a hologram.");
        Options[] options = { Options.NONE };
        String[] plain = withoutOptions(sender, args, options);
        if (plain == null) return true;
        Options set = options[0];
        return switch (plain[1].toLowerCase()) {
            case "list" -> plain.length > 2 ? Reply.usage(sender, "list takes nothing more.", LIST) : list(sender);
            case "demo" -> demo(sender, plain, set);
            case "create" -> !withId(sender, plain, CREATE) || create(sender, plain, set);
            case "open" -> !withId(sender, plain, OPEN) || open(sender, plain, set);
            case "attach" -> !withId(sender, plain, ATTACH) || attach(sender, plain, set);
            case "move" -> !withId(sender, plain, MOVE) || move(sender, plain, set);
            case "remove" -> !withId(sender, plain, REMOVE) || remove(sender, plain);
            default -> usage(sender, plain[1] + " is not create, open, demo, attach, move, remove or list.");
        };
    }

    /**
     * Strips --options from args into options[0]. Only words before the json or ctml count. Null, with a message, if an
     * option is invalid.
     */
    private static String[] withoutOptions(CommandSender sender, String[] args, Options[] options){
        CTMLWindow.Frame[] frame = { null };
        args = Args.withoutSize(sender, args, frame);
        if (args == null) return null;
        List<String> plain = new ArrayList<>();
        CTMLSurface.Facing facing = null;
        Double pitch = null, roll = null, up = null;
        Boolean perPlayer = null;
        Player on = null;
        boolean markup = false;
        for (String arg : args) {
            markup |= arg.startsWith("<") || arg.startsWith("{");
            if (markup || !arg.startsWith("--")) {
                plain.add(arg);
                continue;
            }
            String name = arg.contains("=") ? arg.substring(2, arg.indexOf('=')) : arg.substring(2);
            String value = arg.contains("=") ? arg.substring(arg.indexOf('=') + 1) : "";
            switch (name.toLowerCase()) {
                case "face" -> {
                    try {
                        facing = CTMLSurface.Facing.valueOf(value.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        Reply.fail(sender, "--face is fixed, vertical or camera, not " + value + ".");
                        return null;
                    }
                }
                case "pitch", "roll" -> {
                    if (!Args.NUMBER.matcher(value).matches()) {
                        Reply.fail(sender, "--" + name + " takes a number of degrees, like --" + name + "=15.");
                        return null;
                    }
                    if (name.equalsIgnoreCase("pitch")) pitch = Double.parseDouble(value);
                    else roll = Double.parseDouble(value);
                }
                case "attach" -> {
                    on = Bukkit.getPlayerExact(value);
                    if (on == null) {
                        Reply.fail(sender, value.isEmpty() ? "--attach takes a player, like --attach=Steve."
                                : "No player called " + value + " is online.");
                        return null;
                    }
                }
                case "up" -> {
                    if (!Args.NUMBER.matcher(value).matches()) {
                        Reply.fail(sender, "--up takes a number of blocks, like --up=0.5.");
                        return null;
                    }
                    up = Double.parseDouble(value);
                }
                case "per-player" -> perPlayer = true;
                case "shared" -> perPlayer = false;
                default -> {
                    Reply.fail(sender, arg + " is not an option. They are --face=, --pitch=, --roll=, --size=, --scale=, --per-player, --shared, --attach= and --up=.");
                    return null;
                }
            }
        }
        if (on != null && pitch != null) {
            Reply.fail(sender, "--pitch goes with a place, not with --attach.");
            return null;
        }
        options[0] = new Options(facing, pitch, roll, perPlayer, frame[0], on, up);
        return plain.toArray(String[]::new);
    }

    /** Whether an id was given; prints usage if not. */
    private static boolean withId(CommandSender sender, String[] args, String form){
        if (args.length >= 3) return true;
        Reply.usage(sender, "Give the hologram an id.", form);
        return false;
    }

    /** The player to attach to, or a place read by {@link Args#place}. Null, with a message, if there is neither. */
    private static Spot spot(CommandSender sender, String[] args, int[] next, String usage, Options options){
        if (options.on() != null) {
            if (next[0] < args.length && Args.COORDINATE.matcher(args[next[0]]).matches()) {
                Reply.usage(sender, "--attach takes the place of coordinates and a yaw: leave one of them out.", usage);
                return null;
            }
            return new Spot(null, attachment(options.on(), options));
        }
        if (options.up() != null) {
            Reply.usage(sender, "--up goes with --attach=<player>. To stand it higher, give its coordinates.", usage);
            return null;
        }
        Location at = Args.place(sender, args, next, usage);
        return at == null ? null : new Spot(options.turned(at), null);
    }

    private static Attachment attachment(Player player, Options options){
        return new Attachment(player.getUniqueId(), options.up() == null ? 0 : options.up());
    }

    // ---- the actions ----

    private boolean create(CommandSender sender, String[] args, Options options){
        int[] next = { 3 };
        Spot spot = spot(sender, args, next, CREATE, options);
        if (spot == null) return true;
        CommandText.Markup markup = Args.markup(sender, Args.rest(args, next[0]));
        if (markup == null) return true;
        if (markup.ctml().isEmpty()) return Reply.usage(sender, "There is no ctml to stand there.", CREATE);
        if (!markup.ctml().startsWith("<")) return Reply.fail(sender, "The ctml has to start with a tag, like <ctml>.");
        DOMTreeElement tree = CTMLAPI.buildUI(markup.ctml(), Map.of());
        if (tree == null) return Reply.fail(sender, "That ctml built no ui. The console has its errors.");
        String id = args[2], ctml = markup.ctml();
        Map<String, String> callbacks = markup.callbacks();
        if (options.settings().perPlayer()) {
            return standEach(sender, id, spot, options.settings(),
                    player -> CTMLAPI.buildUI(ctml, Map.of("player", player)), callbacks);
        }
        return stand(sender, id, spot, tree, options.settings(), callbacks);
    }

    private boolean open(CommandSender sender, String[] args, Options options){
        if (args.length < 4) return Reply.usage(sender, "Name the registered ui to stand there.", OPEN);
        DOMTreeElement tree = UIRegistry.getUIFromName(args[3]);
        if (tree == null) {
            return Reply.fail(sender, "No ui called " + args[3] + " is registered. /ctml list registered names the ones that are.");
        }
        int[] next = { 4 };
        Spot spot = spot(sender, args, next, OPEN, options);
        if (spot == null) return true;
        if (next[0] < args.length) return Reply.usage(sender, "open takes only a ui, a place, a yaw and options.", OPEN);
        if (options.settings().perPlayer()) {
            // a tree a player is read from the file the registered one came from, since one cannot be shared
            Path file = ui.resolve(args[3]).normalize();
            if (!file.startsWith(ui) || !Files.isRegularFile(file)) {
                return Reply.fail(sender, "--per-player builds each player's own from the file, and " + args[3]
                        + " is not a file in " + ui + ".");
            }
            return standEach(sender, args[2], spot, options.settings(),
                    player -> CTMLAPI.buildUI(file, Map.of("player", player)), Map.of());
        }
        return stand(sender, args[2], spot, tree, options.settings(), Map.of());
    }

    /**
     * Shows the intro as a hologram with the demo callbacks. Its button switches the same hologram to the full demo.
     */
    private boolean demo(CommandSender sender, String[] args, Options options){
        if (options.settings().perPlayer()) {
            return Reply.fail(sender, "The demo shows the registered intro, and one tree cannot be every player's own: it can only be --shared.");
        }
        int[] next = { 2 };
        String id = "demo";
        if (args.length > 2 && !Args.COORDINATE.matcher(args[2]).matches()) {
            id = args[2];
            next[0] = 3;
        }
        Spot spot = spot(sender, args, next, DEMO, options);
        if (spot == null) return true;
        if (next[0] < args.length) return Reply.usage(sender, "demo takes only an id, a place, a yaw and options.", DEMO);
        boolean replacing = CraftytmlPaper.holograms().get(id) != null;
        try {
            if (!DemoIntro.open(spot.on() != null ? new HologramRenderer(spot.on(), id, options.settings())
                    : new HologramRenderer(spot.at(), id, options.settings()))) {
                return Reply.fail(sender, DemoIntro.INTRO_UI + " is not loaded. Put it in " + ui + " and restart.");
            }
        } catch (RuntimeException e) {
            return Reply.fail(sender, "Could not put up the demo: " + e.getMessage());
        }
        return Reply.done(sender, (replacing ? "Replaced hologram " : "Put up the demo as hologram ") + id
                + " " + where(CraftytmlPaper.holograms().get(id)) + ".");
    }

    private static boolean attach(CommandSender sender, String[] args, Options options){
        if (args.length > 4) return Reply.usage(sender, "attach takes only an id, a player and --up=.", ATTACH);
        String id = args[2];
        if (!new Options(null, null, null, null, null, null, options.up()).equals(options)) {
            return Reply.usage(sender, "attach takes no option but --up=: the rest is set when a hologram is put up.", ATTACH);
        }
        if (args.length == 3 && !(sender instanceof Player)) return Reply.usage(sender, "Name the player to attach it to.", ATTACH);
        Player player = Args.target(sender, args, 3);
        if (player == null) return true;
        if (!CraftytmlPaper.holograms().attach(id, attachment(player, options))) {
            return Reply.fail(sender, "There is no hologram called " + id + ".");
        }
        return Reply.done(sender, "Attached hologram " + id + " to " + player.getName() + ".");
    }

    private static boolean move(CommandSender sender, String[] args, Options options){
        String id = args[2];
        CTMLHolograms holograms = CraftytmlPaper.holograms();
        if (holograms.get(id) == null) return Reply.fail(sender, "There is no hologram called " + id + ".");
        if (options.facing() != null || options.perPlayer() != null || options.frame() != null) {
            return Reply.usage(sender, "Which way a hologram faces, its size and whether it is per player are set when it is put up: "
                    + "put it up again under the same id to change them.", MOVE);
        }
        if (options.on() != null || options.up() != null) {
            return Reply.usage(sender, "move stands it somewhere. To put it on a player, attach it.", ATTACH);
        }
        int[] next = { 3 };
        Location at = Args.place(sender, args, next, MOVE);
        if (at == null) return true;
        if (next[0] < args.length) return Reply.usage(sender, "move takes only a place, a yaw, a pitch and a roll.", MOVE);
        options.turned(at);
        if (options.roll() != null) holograms.move(id, at, options.roll());
        else holograms.move(id, at);
        return Reply.done(sender, "Moved hologram " + id + " to " + describe(holograms.get(id)) + ".");
    }

    private static boolean remove(CommandSender sender, String[] args){
        if (args.length > 3) return Reply.usage(sender, "remove takes only the id.", REMOVE);
        if (!CraftytmlPaper.holograms().remove(args[2])) return Reply.fail(sender, "There is no hologram called " + args[2] + ".");
        return Reply.done(sender, "Removed hologram " + args[2] + ".");
    }

    /** Lists holograms with their locations. Also used by /ctml list running. */
    static boolean list(CommandSender sender){
        List<CTMLHologram> standing = CraftytmlPaper.holograms().all();
        if (standing.isEmpty()) return Reply.fail(sender, "No holograms are standing.");
        Reply.heading(sender, "Holograms (" + standing.size() + "):");
        for (CTMLHologram hologram : standing) Reply.entry(sender, hologram.id(), describe(hologram));
        return true;
    }

    /** The player a hologram is on, or its location, after a word that says which. */
    private static String where(CTMLHologram hologram){
        return (hologram.attachment() != null ? "" : "at ") + place(hologram);
    }

    private static String place(CTMLHologram hologram){
        if (hologram.attachment() == null) return Reply.describe(hologram.location());
        Player player = Bukkit.getPlayer(hologram.attachment().player());
        return "on " + (player == null ? hologram.attachment().player().toString() : player.getName());
    }

    /** A hologram's place, pitch and roll if set, facing, size if not the usual, and audience. */
    private static String describe(CTMLHologram hologram){
        CTMLHologram.Settings settings = hologram.settings();
        Location at = hologram.location();
        StringBuilder out = new StringBuilder(place(hologram));
        if (at.getPitch() != 0) out.append(String.format(", pitch %.0f", at.getPitch()));
        if (settings.roll() != 0) out.append(String.format(", roll %.0f", settings.roll()));
        if (settings.facing() != CTMLSurface.Facing.FIXED) out.append(", turning to face ")
                .append(settings.facing() == CTMLSurface.Facing.CAMERA ? "each viewer" : "each viewer upright");
        CTMLWindow.Frame frame = settings.frame(), usual = CTMLWindow.Frame.DEFAULT;
        if (frame.width() != usual.width() || frame.height() != usual.height()) {
            out.append(", ").append(frame.width()).append("x").append(frame.height()).append(" pixels");
        }
        if (frame.blocksPerPixel() != usual.blocksPerPixel()) {
            out.append(String.format(", scale %.2f", frame.blocksPerPixel() / usual.blocksPerPixel()));
        }
        out.append(hologram.isPerPlayer() ? ", one for each player" : ", shared");
        return out.toString();
    }

    /** Places a shared tree under an id, with the id's variables and callbacks plus the given ones. */
    private boolean stand(CommandSender sender, String id, Spot spot, DOMTreeElement tree,
                          CTMLHologram.Settings settings, Map<String, String> callbacks){
        CTMLHolograms holograms = CraftytmlPaper.holograms();
        boolean replacing = holograms.get(id) != null;
        DOMContext ctx = executed.context(id, tree, () -> {
            CTMLHologram standing = CraftytmlPaper.holograms().get(id);
            return standing == null ? null : standing.presser();
        }, callbacks);
        return put(sender, id, replacing, () -> spot.on() != null ? holograms.spawn(id, spot.on(), tree, ctx, settings)
                : holograms.spawn(id, spot.at(), tree, ctx, settings));
    }

    /**
     * Places a per-player hologram: each nearby player gets their own tree, with the id's variables and callbacks plus
     * the given ones, and {player} set to them.
     */
    private boolean standEach(CommandSender sender, String id, Spot spot, CTMLHologram.Settings settings,
                              Function<Player, DOMTreeElement> build, Map<String, String> callbacks){
        CTMLHolograms holograms = CraftytmlPaper.holograms();
        boolean replacing = holograms.get(id) != null;
        Function<Player, CTMLHologram.Content> factory = player -> {
            DOMTreeElement tree = build.apply(player);
            if (tree == null) return null;
            UUID own = player.getUniqueId();
            return new CTMLHologram.Content(tree, executed.context(id, tree, () -> Bukkit.getPlayer(own), callbacks));
        };
        return put(sender, id, replacing, () -> spot.on() != null ? holograms.spawn(id, spot.on(), factory, settings)
                : holograms.spawn(id, spot.at(), factory, settings));
    }

    /** Places one and reports the result. */
    private static boolean put(CommandSender sender, String id, boolean replacing, Supplier<CTMLHologram> spawn){
        CTMLHologram hologram;
        try {
            hologram = spawn.get();
        } catch (RuntimeException e) {
            CraftytmlPaper.getPlugin(CraftytmlPaper.class).getLogger().log(Level.SEVERE, "could not put up hologram " + id, e);
            return Reply.fail(sender, "Could not put up hologram " + id + ": " + e.getMessage());
        }
        return Reply.done(sender, (replacing ? "Replaced hologram " : "Put up hologram ") + id + " "
                + (hologram.attachment() != null ? "" : "at ") + describe(hologram) + ".");
    }

    // ---- tab completion ----

    /** Completes the action, id, location, yaw, and for create the json and ctml. */
    @Override
    public List<String> complete(CommandSender sender, String[] args){
        String typed = args[args.length - 1];
        if (args.length > 2 && typed.startsWith("-")) {
            if (typed.startsWith("--attach=")) {
                return Args.matching(Args.players().stream().map(name -> "--attach=" + name).toList(), typed);
            }
            return Args.matching(switch (args[1].toLowerCase()) {
                case "move" -> TURNS;
                case "attach" -> List.of("--up=");
                default -> OPTIONS;
            }, typed);
        }
        // the options already written take no part in where the rest of the arguments fall
        args = Args.withoutOptions(args);
        int at = args.length - 1;
        if (at == 1) return Args.matching(ACTIONS, typed);
        String action = args[1].toLowerCase();
        if (action.equals("demo")) {
            List<String> options = new ArrayList<>(List.of("~"));
            options.addAll(YAWS);
            if (at == 2) options.add("demo");
            return Args.matching(options, typed);
        }
        if (at == 2) return action.equals("list") ? List.of() : Args.matching(Args.hologramIds(), typed);
        if (action.equals("attach")) return at == 3 ? Args.matching(Args.players(), typed) : List.of();
        if (action.equals("remove") || action.equals("list")) return List.of();

        int from = 3;
        if (action.equals("open")) {
            if (at == 3) return Args.matching(List.copyOf(UIRegistry.getAllNames()), typed);
            from = 4;
        }
        // a place is three coordinates, then a yaw
        int placed = 0;
        while (from + placed < at && placed < 3 && Args.COORDINATE.matcher(args[from + placed]).matches()) placed++;
        List<String> options = new ArrayList<>();
        if (placed < 3 && (placed > 0 || at == from)) options.add("~");
        if (placed == 0 || placed == 3) {
            boolean yawGiven = from + placed < at && Args.NUMBER.matcher(args[from + placed]).matches();
            if (!yawGiven) options.addAll(YAWS);
            if (action.equals("create")) {
                options.add("{\"callback\":\"/command\"}");
                options.add("<ctml");
            }
        }
        return Args.matching(options, typed);
    }
}
