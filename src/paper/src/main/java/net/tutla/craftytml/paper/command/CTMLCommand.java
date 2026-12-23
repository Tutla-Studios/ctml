package net.tutla.craftytml.paper.command;

import net.tutla.craftytml.paper.command.executor.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code /ctml}: shows trees to players or places them in the world. Dispatches to a subcommand class by the first
 * word; each class holds its own usage, help and completion.
 * <ul>
 * <li>{@link OpenCommand}, {@link RunCommand}, {@link DemoCommand}, {@link CloseCommand}: windows.
 * <li>{@link ExecuteCommand}: inline markup.
 * <li>{@link HologramCommand}: in-world uis.
 * <li>{@link VariableCommand}, {@link CallbackCommand}: variables and callbacks of executed uis and holograms.
 * <li>{@link ListCommand}, {@link HelpCommand}.
 * </ul>
 * Output goes through {@link Reply}; parsing through {@link Args}.
 */
public final class CTMLCommand implements TabExecutor {
    private final Map<String, Subcommand> subcommands = new LinkedHashMap<>();
    private final HelpCommand help;

    /** Creates the command, running scripts from this ui folder and setting variables and callbacks here. */
    public CTMLCommand(Path ui, ExecutedUIs executed){
        add(new OpenCommand());
        add(new RunCommand(ui));
        add(new ExecuteCommand(executed));
        add(new HologramCommand(ui, executed));
        add(new VariableCommand(executed));
        add(new CallbackCommand(executed));
        add(new ListCommand(ui));
        add(new DemoCommand(ui));
        add(new CloseCommand());
        help = new HelpCommand(subcommands.values());
        add(help);
    }

    private void add(Subcommand subcommand){
        subcommands.put(subcommand.name(), subcommand);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args){
        if (args.length == 0) return help.all(sender);
        Subcommand subcommand = subcommands.get(args[0].toLowerCase());
        if (subcommand == null) {
            Reply.fail(sender, "There is no /ctml " + args[0] + ".");
            return help.all(sender);
        }
        return subcommand.run(sender, args);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args){
        if (args.length == 1) return Args.matching(List.copyOf(subcommands.keySet()), args[0]);
        Subcommand subcommand = subcommands.get(args[0].toLowerCase());
        return subcommand == null ? List.of() : subcommand.complete(sender, args);
    }
}
