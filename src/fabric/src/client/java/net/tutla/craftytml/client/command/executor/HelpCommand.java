package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;

import java.util.Collection;
import java.util.List;

/** {@code /ctml help [command]}: lists subcommands, or details one. Reads from the subcommands. */
public final class HelpCommand extends Subcommand {
    private final Collection<Subcommand> subcommands;

    public HelpCommand(Collection<Subcommand> subcommands){
        super("help", "/ctml help [command]", "Shows these commands, or one of them in detail.",
                "On a server with a /ctml of its own, that one answers. /ctmlc is always this one.");
        this.subcommands = subcommands;
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length > 2) throw usage("help takes at most one command.");
        if (args.length == 1) {
            all(sender);
            return;
        }
        for (Subcommand page : subcommands) {
            if (!page.name().equalsIgnoreCase(args[1])) continue;
            Reply.heading(sender, page.usage());
            Reply.line(sender, page.summary());
            for (String line : page.detail()) Reply.line(sender, " " + line);
            return;
        }
        throw usage("There is no /ctml " + args[1] + ".");
    }

    @Override
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        return args.length == 2 ? CommandText.matching(subcommands.stream().map(Subcommand::name).toList(), args[1]) : List.of();
    }

    /** Lists every subcommand with usage and summary. */
    public void all(FabricClientCommandSource sender){
        Reply.heading(sender, "CraftyTML commands on your client (/ctml help <command> for more):");
        for (Subcommand each : subcommands) Reply.entry(sender, each.usage(), " - ", each.summary());
    }
}
