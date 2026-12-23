package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;

import java.util.List;
import java.util.Map;

/** Shared base for {@code variable} and {@code callback}: list, put or remove what is set on a ui's name. */
abstract class StoreCommand extends Subcommand {
    protected final ExecutedUIs executed;
    /** "variable" or "callback". */
    private final String kind;
    /** Between an entry and its value in a list. */
    private final String joiner;

    StoreCommand(String kind, String joiner, String usage, String summary, ExecutedUIs executed, String... detail){
        super(kind, usage, summary, detail);
        this.kind = kind;
        this.joiner = joiner;
        this.executed = executed;
    }

    /** A name's entries, empty if it has none. */
    abstract Map<String, ?> entries(String name);

    /** Sets an entry. Returns how many open uis it reached. */
    abstract int put(String name, String key, String value);

    /** Removes an entry. Returns whether it existed. */
    abstract boolean remove(String name, String key);

    /** Message for a put, before the reach count. */
    abstract String putMessage(String name, String key, String value);

    /** Completions for the value's first word. */
    abstract List<String> values(FabricClientCommandSource sender, String name, String key);

    /** A value as it is listed. */
    String shown(Object value){ return String.valueOf(value); }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length < 2) throw usage("Say whether to list, put or remove " + kind + "s.");
        String action = args[1].toLowerCase();
        if (action.equals("list")) {
            if (args.length > 3) throw usage("list takes at most a ui name.");
            list(sender, args.length == 3 ? args[2] : null);
            return;
        }
        if (!action.equals("put") && !action.equals("remove")) throw usage(args[1] + " is not list, put or remove.");
        if (args.length < 3) throw usage("Name the ui the " + kind + " is for.");
        if (args.length < 4) throw usage("Name the " + kind + ".");
        String name = args[2], key = args[3];

        if (action.equals("remove")) {
            if (args.length > 4) throw usage("remove takes only a ui name and a " + kind + ".");
            if (!remove(name, key)) throw new IllegalArgumentException(name + " has no " + kind + " " + key + ".");
            Reply.done(sender, "Removed " + kind + " " + key + " from " + name + ".");
            return;
        }
        if (args.length < 5) throw usage("Say what to set the " + kind + " to.");
        String value = CommandText.rest(args, 4);
        int open = put(name, key, value);
        Reply.done(sender, putMessage(name, key, value)
                + (open == 0 ? "" : ", in " + open + (open == 1 ? " open ui" : " open uis")) + ".");
    }

    /** Lists one name's entries, or every name's if null. */
    private void list(FabricClientCommandSource sender, String name){
        boolean any = false;
        for (String each : name != null ? List.of(name) : executed.names()) {
            Map<String, ?> entries = entries(each);
            if (entries.isEmpty()) continue;
            any = true;
            Reply.heading(sender, each + " (" + entries.size() + " " + kind + (entries.size() == 1 ? "" : "s") + "):");
            entries.forEach((key, value) -> Reply.entry(sender, key, joiner, shown(value)));
        }
        if (!any) throw new IllegalArgumentException(name == null ? "No ui has any " + kind + "s." : name + " has no " + kind + "s.");
    }

    /** Completes the action, the name, existing entries, then the value. */
    @Override
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        String typed = args[args.length - 1];
        boolean put = args[1].equalsIgnoreCase("put");
        return CommandText.matching(switch (args.length) {
            case 2 -> List.of("list", "put", "remove");
            case 3 -> List.copyOf(executed.names());
            case 4 -> args[1].equalsIgnoreCase("list") ? List.of() : List.copyOf(entries(args[2]).keySet());
            case 5 -> put ? values(sender, args[2], args[3]) : List.of();
            default -> List.of();
        }, typed);
    }
}
