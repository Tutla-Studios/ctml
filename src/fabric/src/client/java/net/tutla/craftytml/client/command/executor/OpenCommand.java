package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.UIRegistry;

import java.util.List;
import java.util.Map;

/** {@code /ctml open <name>}: opens a registered ui as a screen. */
public final class OpenCommand extends Subcommand {
    private final ExecutedUIs executed;

    public OpenCommand(ExecutedUIs executed){
        super("open", "/ctml open <name>", "Opens a registered ui as a screen.",
                "name is a ui in the registry: /ctml list registered names them.",
                "variable and callback reach it by that name.");
        this.executed = executed;
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length < 2) throw usage("Name the ui to open.");
        if (args.length > 2) throw usage("Too many arguments.");
        DOMTreeElement tree = UIRegistry.getUIFromName(args[1]);
        if (tree == null) {
            throw new IllegalArgumentException("No ui called " + args[1] + " is loaded. /ctml list names the ones that are.");
        }
        executed.open(args[1], tree, executed.context(args[1], null, tree, Map.of()));
        Reply.done(sender, "Opened " + args[1] + ".");
    }

    @Override
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        return args.length == 2 ? CommandText.matching(List.copyOf(UIRegistry.getAllNames()), args[1]) : List.of();
    }
}
