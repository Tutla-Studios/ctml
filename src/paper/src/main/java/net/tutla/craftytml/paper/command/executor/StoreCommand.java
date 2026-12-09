package net.tutla.craftytml.paper.command.executor;

import net.tutla.craftytml.paper.command.Args;
import net.tutla.craftytml.paper.command.ExecutedUIs;
import net.tutla.craftytml.paper.command.Reply;
import net.tutla.craftytml.paper.command.Subcommand;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Shared base for {@code variable} and {@code callback}: list, put or remove entries on an executed ui name or hologram
 * id. Subclasses supply naming and messages.
 */
public abstract class StoreCommand extends Subcommand {
    protected final ExecutedUIs executed;
    /** "variable" or "callback". */
    private final String kind;

    public StoreCommand(String kind, String usage, String summary, ExecutedUIs executed, String... detail){
        super(kind, usage, summary, detail);
        this.kind = kind;
        this.executed = executed;
    }

    // ---- what each kind says for itself ----

    /** A name's entries, or null. */
    abstract Map<String, String> entries(String name);

    /** Sets an entry. Returns how many open uis it reached. */
    abstract int put(String name, String key, String value);

    /** Removes an entry. Returns whether it existed. */
    abstract boolean remove(String name, String key);

    /** Message for a put, before the reach count. */
    abstract String putMessage(String name, String key, String value);

    /** Placeholder text for the entry name in usage. */
    abstract String nameTheKey();
    abstract String giveTheValue();
    abstract String valueWord();

    /** Separator between entry and value in list output. */
    abstract String joiner();
    String shown(String value){ return value; }

    /** Completions for the entry name and each value word. */
    abstract List<String> keys(String name, String action);
    abstract List<String> values(String name, String key, int word);

    // ---- list, put and remove ----

    @Override
    public boolean run(CommandSender sender, String[] args){
        if (args.length < 2) return usage(sender, "Say whether to list, put or remove " + kind + "s.");
        String action = args[1].toLowerCase();
        if (action.equals("list")) {
            if (args.length > 3) return usage(sender, "list takes at most a ui name.");
            return list(sender, args.length == 3 ? args[2] : null);
        }
        if (!action.equals("put") && !action.equals("remove")) {
            return usage(sender, args[1] + " is not list, put or remove.");
        }
        if (args.length < 3) return usage(sender, "Name the ui the " + kind + " is for.");
        if (args.length < 4) return usage(sender, nameTheKey());
        String name = args[2], key = args[3];

        if (action.equals("remove")) {
            if (args.length > 4) return usage(sender, "remove takes no " + valueWord() + ".");
            if (!remove(name, key)) return Reply.fail(sender, name + " has no " + kind + " " + key + ".");
            return Reply.done(sender, "Removed " + kind + " " + key + " from " + name + ".");
        }
        if (args.length < 5) return usage(sender, giveTheValue());
        String value = Args.rest(args, 4);
        int open = put(name, key, value);
        return Reply.done(sender, putMessage(name, key, value) + Reply.reached(open) + ".");
    }

    /** Lists one name's entries, or every name's if none given. */
    private boolean list(CommandSender sender, String name){
        List<String> names = new ArrayList<>();
        if (name != null) names.add(name);
        else executed.names().forEach(names::add);

        boolean any = false;
        for (String each : names) {
            Map<String, String> entries = entries(each);
            if (entries == null) continue;
            any = true;
            sender.sendMessage(ChatColor.GOLD + each + ChatColor.GRAY + " (" + entries.size() + " "
                    + kind + (entries.size() == 1 ? "" : "s") + "):");
            entries.forEach((key, value) -> sender.sendMessage(ChatColor.GRAY + "  " + ChatColor.WHITE + key
                    + ChatColor.GRAY + joiner() + ChatColor.WHITE + shown(value)));
        }
        if (!any) {
            return Reply.fail(sender, name == null ? "No ui has any " + kind + "s." : name + " has no " + kind + "s.");
        }
        return true;
    }

    /** Completes the action, the name, existing entries, then the value. */
    @Override
    public List<String> complete(CommandSender sender, String[] args){
        String typed = args[args.length - 1];
        int at = args.length - 1;
        if (at == 1) return Args.matching(List.of("list", "put", "remove"), typed);
        String action = args[1].toLowerCase();
        if (at == 2) return Args.matching(Args.uiNames(executed), typed);
        if (action.equals("list")) return List.of();
        if (at == 3) return Args.matching(keys(args[2], action), typed);
        if (!action.equals("put")) return List.of();
        return Args.matching(values(args[2], args[3], at - 4), typed);
    }

    /** A name's existing keys, sorted. */
    protected Set<String> existing(String name){
        Set<String> keys = new TreeSet<>();
        Map<String, String> had = entries(name);
        if (had != null) keys.addAll(had.keySet());
        return keys;
    }
}
