package net.tutla.craftytml.paper.command;

import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.command.executor.ExecuteCommand;
import net.tutla.craftytml.paper.render.CTMLHologram;
import net.tutla.craftytml.paper.render.CTMLWindow;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.help.HelpTopic;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Argument parsing and tab completion lists for {@code /ctml}. */
public final class Args {
    public static final List<String> SELECTORS = List.of("@a", "@p", "@s", "@r");
    public static final Pattern COORDINATE = CommandText.COORDINATE;
    public static final Pattern NUMBER = CommandText.NUMBER;

    private Args(){}

    /** Arguments from an index on, joined with spaces. */
    public static String rest(String[] args, int from){
        return CommandText.rest(args, from);
    }

    /** The player named at that index, or the sender if none. Returns null with a message if there is no one. */
    public static Player target(CommandSender sender, String[] args, int at){
        if (args.length > at) {
            Player named = Bukkit.getPlayerExact(args[at]);
            if (named == null) Reply.fail(sender, "No player called " + args[at] + " is online.");
            return named;
        }
        if (sender instanceof Player player) return player;
        Reply.fail(sender, "The console has no window: name the player to show it to.");
        return null;
    }

    // ---- sizes ----

    /** The options {@link #withoutSize} reads, as completion offers them. */
    public static final List<String> SIZES = List.of("--size=", "--scale=");

    /**
     * Strips --size= and --scale= from args into frame[0], which stays null if neither is given. Only words before the
     * json or ctml count. Null, with a message, if one is invalid.
     */
    public static String[] withoutSize(CommandSender sender, String[] args, CTMLWindow.Frame[] frame){
        List<String> plain = new ArrayList<>();
        boolean markup = false;
        for (String arg : args) {
            markup |= CommandText.isMarkup(arg);
            String option = arg.toLowerCase();
            CTMLWindow.Frame old = frame[0] == null ? CTMLWindow.Frame.DEFAULT : frame[0];
            if (!markup && option.startsWith("--size")) {
                Matcher size = CommandText.SIZE.matcher(option.substring(Math.min(option.length(), "--size=".length())));
                if (!size.matches()) {
                    Reply.fail(sender, "--size takes a width and a height in pixels, like --size=480x270.");
                    return null;
                }
                frame[0] = new CTMLWindow.Frame(Integer.parseInt(size.group(1)), Integer.parseInt(size.group(2)),
                        old.blocksPerPixel(), old.distance());
            } else if (!markup && option.startsWith("--scale")) {
                String scale = option.substring(Math.min(option.length(), "--scale=".length()));
                if (!NUMBER.matcher(scale).matches() || Double.parseDouble(scale) <= 0) {
                    Reply.fail(sender, "--scale takes a number more than 0, like --scale=2.");
                    return null;
                }
                frame[0] = new CTMLWindow.Frame(old.width(), old.height(),
                        CTMLWindow.Frame.DEFAULT.blocksPerPixel() * Double.parseDouble(scale), old.distance());
            } else {
                plain.add(arg);
            }
        }
        return plain.toArray(String[]::new);
    }

    /** The args completion counts: those already written without their --options, and the one being typed. */
    public static String[] withoutOptions(String[] args){
        return CommandText.withoutOptions(args);
    }

    // ---- the json in front of markup ----

    /** Splits leading callback json from the text. Null, with a message, if the json is malformed. */
    public static CommandText.Markup markup(CommandSender sender, String text){
        try {
            return CommandText.markup(text);
        } catch (IllegalArgumentException e) {
            Reply.fail(sender, e.getMessage());
            return null;
        }
    }

    // ---- places ----

    /**
     * Reads a location from args at next[0], advancing it: three coordinates (number or ~) then a yaw, each optional.
     * Defaults to 3 blocks in front of the sender, facing them. Null, with usage, if there is no location.
     */
    public static Location place(CommandSender sender, String[] args, int[] next, String usage){
        Location base = switch (sender) {
            case Player player -> player.getLocation();
            case BlockCommandSender block -> block.getBlock().getLocation().add(0.5, 0, 0.5);
            case Entity entity -> entity.getLocation();
            default -> null;
        };
        int i = next[0];
        Location at;
        if (args.length >= i + 3 && COORDINATE.matcher(args[i]).matches()
                && COORDINATE.matcher(args[i + 1]).matches() && COORDINATE.matcher(args[i + 2]).matches()) {
            boolean relative = args[i].startsWith("~") || args[i + 1].startsWith("~") || args[i + 2].startsWith("~");
            if (relative && base == null) {
                Reply.fail(sender, "The console has no place for ~ to be measured from: give the coordinates in full.");
                return null;
            }
            World world = base != null ? base.getWorld() : Bukkit.getWorlds().getFirst();
            at = new Location(world, CommandText.coordinate(args[i], base == null ? 0 : base.getX()),
                    CommandText.coordinate(args[i + 1], base == null ? 0 : base.getY()),
                    CommandText.coordinate(args[i + 2], base == null ? 0 : base.getZ()));
            i += 3;
        } else if (sender instanceof Player player) {
            Location eye = player.getEyeLocation();
            at = eye.clone().add(eye.getDirection().multiply(3));
        } else if (base != null) {
            at = base.clone().add(0, 1.5, 0);
        } else {
            Reply.usage(sender, "The console has to say where it goes: x y z.", usage);
            return null;
        }

        if (i < args.length && NUMBER.matcher(args[i]).matches()) {
            at.setYaw(Float.parseFloat(args[i]));
            at.setPitch(0);
            i++;
        } else {
            // turned to face whoever put it there, across the ground
            Location from = sender instanceof Player player ? player.getEyeLocation() : base;
            Vector towards = from == null ? null : from.toVector().subtract(at.toVector()).setY(0);
            if (towards != null && towards.lengthSquared() > 1e-4) at.setDirection(towards);
            else at.setYaw(0);
            at.setPitch(0);
        }
        next[0] = i;
        return at;
    }

    // ---- what tab completion offers ----

    /** Options starting with the typed prefix. */
    public static List<String> matching(List<String> options, String typed){
        return CommandText.matching(options, typed);
    }

    public static List<String> players(){
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }

    public static List<String> hologramIds(){
        return CraftytmlPaper.holograms().all().stream().map(CTMLHologram::id).toList();
    }

    /** Possible executed ui names: default, named ones, open ones and holograms. */
    public static List<String> uiNames(ExecutedUIs executed){
        Set<String> names = new TreeSet<>();
        names.add(ExecuteCommand.DEFAULT_NAME);
        executed.names().forEach(names::add);
        for (CTMLWindow window : CraftytmlPaper.windows().all()) names.add(window.name());
        names.addAll(hologramIds());
        return List.copyOf(names);
    }

    /** All server commands with a slash, for callbacks. */
    public static List<String> serverCommands(){
        Set<String> commands = new TreeSet<>();
        for (HelpTopic topic : Bukkit.getHelpMap().getHelpTopics()) {
            if (topic.getName().startsWith("/")) commands.add(topic.getName());
        }
        return List.copyOf(commands);
    }
}
