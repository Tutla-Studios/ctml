package net.tutla.craftytml.client.command;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.List;

/**
 * One subcommand of the client's {@code /ctml}: usage, help, behaviour and completion. {@link CTMLCommand} dispatches
 * to it by name and prints what it throws.
 *
 * <p>args still includes the subcommand name, so the first argument is at index 1.
 */
public abstract class Subcommand {
    /** Bad input, reported with how it should have been written. */
    static final class UsageException extends IllegalArgumentException {
        final String form;

        UsageException(String problem, String form){
            super(problem);
            this.form = form;
        }
    }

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

    /** Runs it and says what it did, or throws an IllegalArgumentException that says why not. */
    public abstract void run(FabricClientCommandSource sender, String[] args);

    /** Completions for the last argument. None by default. */
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        return List.of();
    }

    /** The error for bad input, with the usage. */
    protected IllegalArgumentException usage(String problem){
        return usage(problem, usage);
    }

    protected static IllegalArgumentException usage(String problem, String form){
        return new UsageException(problem, form);
    }
}
