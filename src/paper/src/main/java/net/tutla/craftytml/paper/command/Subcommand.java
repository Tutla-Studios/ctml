package net.tutla.craftytml.paper.command;

import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * One {@code /ctml} subcommand: usage, help, behaviour and completion. {@link CTMLCommand} dispatches to it by name.
 *
 * <p>args still includes the subcommand name, so the first argument is at index 1.
 */
public abstract class Subcommand {
    private final String name;
    private final String usage;
    private final String summary;
    private final List<String> detail;

    /** Creates a subcommand with its usage, one-line summary and extra help lines. */
    protected Subcommand(String name, String usage, String summary, String... detail){
        this.name = name;
        this.usage = usage;
        this.summary = summary;
        this.detail = List.of(detail);
    }

    public String name(){ return name; }
    public String usage(){ return usage; }
    public String summary(){ return summary; }
    public List<String> detail(){ return detail; }

    /** Runs it. Always reports something: success, the failure reason, or usage. */
    public abstract boolean run(CommandSender sender, String[] args);

    /** Completions for the last argument. None by default. */
    public List<String> complete(CommandSender sender, String[] args){
        return List.of();
    }

    /** Reports bad input followed by the usage. */
    protected boolean usage(CommandSender sender, String problem){
        return Reply.usage(sender, problem, usage);
    }
}
