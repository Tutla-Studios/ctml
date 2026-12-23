package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.CTMLAPI;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** {@code /ctml execute [name] [json] <ctml>}: opens inline markup as a screen. The json maps callbacks to commands. */
public final class ExecuteCommand extends Subcommand {
    /** Name used when none is given. */
    private static final String DEFAULT_NAME = "default";

    private final ExecutedUIs executed;

    public ExecuteCommand(ExecutedUIs executed){
        super("execute", "/ctml execute [name] [json] <ctml>", "Opens ctml written into the command itself as a screen.",
                "name is what variable and callback find it by, and defaults to default.",
                "json maps callbacks to commands you run by pressing them: {\"home\":\"warp home\"}. {player} in one is your name.",
                "Everything after that is the ctml.");
        this.executed = executed;
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length < 2) throw usage("Give the ctml to show.");
        int at = 1;
        String name = DEFAULT_NAME;
        if (!CommandText.isMarkup(args[at])) name = args[at++];
        CommandText.Markup markup = CommandText.markup(CommandText.rest(args, at));
        if (markup.ctml().isEmpty()) throw usage("There is no ctml to show.");
        DOMTreeElement tree = build(sender, markup.ctml());
        executed.open(name, tree, executed.context(name, null, tree, markup.callbacks()));
        int callbacks = markup.callbacks().size();
        Reply.done(sender, "Showing " + name + (callbacks == 0 ? "" : " with " + callbacks
                + (callbacks == 1 ? " callback" : " callbacks")) + ".");
    }

    /** Builds markup typed into a command. */
    static DOMTreeElement build(FabricClientCommandSource sender, String ctml){
        if (!ctml.startsWith("<")) throw new IllegalArgumentException("The ctml has to start with a tag, like <ctml>.");
        DOMTreeElement tree = CTMLAPI.buildUI(ctml, Map.of("player", sender.getPlayer()));
        if (tree == null) throw new IllegalArgumentException("That ctml built no ui. The log has its errors.");
        return tree;
    }

    /** Completes the name, then the json and the ctml. */
    @Override
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        String typed = args[args.length - 1];
        int last = args.length - 1;
        int at = last > 1 && !CommandText.isMarkup(args[1]) ? 2 : 1;
        List<String> options = new ArrayList<>();
        if (last == 1) {
            options.add(DEFAULT_NAME);
            options.addAll(executed.names());
        }
        if (last == at) {
            options.add("{\"callback\":\"/command\"}");
            options.add("<ctml");
        } else if (!args[at].startsWith("{") || String.join(" ", Arrays.copyOfRange(args, at, last)).contains("}")) {
            options.addAll(List.of("<div", "<span", "<button", "</ctml>"));
        }
        return CommandText.matching(options, typed);
    }
}
