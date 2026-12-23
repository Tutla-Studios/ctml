package net.tutla.craftytml.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.tutla.craftytml.client.command.executor.*;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The client's {@code /ctml}: screens and holograms that only this player sees, with the words of a server's
 * {@code /ctml}. Dispatches to a subcommand class by the first word.
 *
 * <p>Where the server has a {@code /ctml} this player may use, that name is the server's. {@code /ctmlc} is always the
 * client's.
 */
public final class CTMLCommand {
    /** The name that is left to a server that has it. */
    private static final String SHARED = "ctml";
    private static final String OWN = "ctmlc";
    /** What follows the name. No server calls its argument this, which tells the two commands apart. */
    private static final String WORDS = "ctml client words";

    private final Map<String, Subcommand> subcommands = new LinkedHashMap<>();
    private final HelpCommand help;

    private CTMLCommand(Path ui, ExecutedUIs executed){
        add(new OpenCommand(executed));
        add(new RunCommand(ui, executed));
        add(new ExecuteCommand(executed));
        add(new HologramCommand(ui, executed));
        add(new VariableCommand(executed));
        add(new CallbackCommand(executed));
        add(new ListCommand(ui, executed));
        add(new DemoCommand(ui));
        add(new CloseCommand());
        help = new HelpCommand(subcommands.values());
        add(help);
    }

    private void add(Subcommand subcommand){
        subcommands.put(subcommand.name(), subcommand);
    }

    /** Called once from the client's initialiser. */
    public static void register(Path ui, ExecutedUIs executed){
        CTMLCommand command = new CTMLCommand(ui, executed);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> command.addTo(dispatcher));
    }

    private void addTo(CommandDispatcher<FabricClientCommandSource> dispatcher){
        dispatcher.register(named(SHARED).requires(sender -> !serverHasIt(sender)));
        dispatcher.register(named(OWN));
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> named(String name){
        return ClientCommands.literal(name)
                .executes(context -> run(context.getSource(), ""))
                .then(ClientCommands.argument(WORDS, StringArgumentType.greedyString())
                        .suggests((context, builder) -> {
                            // only the last word is completed, so that is where the suggestions go
                            SuggestionsBuilder last = builder.createOffset(builder.getStart()
                                    + builder.getRemaining().lastIndexOf(' ') + 1);
                            // the server's part of the tree hands over a plain context, which is this one all the same
                            complete((FabricClientCommandSource) (Object) context.getSource(), builder.getRemaining())
                                    .forEach(last::suggest);
                            return last.buildFuture();
                        })
                        .executes(context -> run(context.getSource(), StringArgumentType.getString(context, WORDS))));
    }

    /** Whether the server sent a command of the shared name. This one is in the same tree once it is in use. */
    private static boolean serverHasIt(FabricClientCommandSource sender){
        ClientPacketListener connection = sender.getClient().getConnection();
        if (connection == null) return false;
        List<ParsedCommandNode<SuggestionContext>> found = connection.commandSuggestions()
                .parse(SHARED, connection.getSuggestionsProvider()).parseResults().getContext().getNodes();
        return !found.isEmpty() && found.getFirst().getNode().getChild(WORDS) == null;
    }

    /** Runs once the chat has closed: it would take a screen opened from under it away again. */
    private int run(FabricClientCommandSource sender, String words){
        String[] args = words.isBlank() ? new String[0] : words.strip().split(" ");
        sender.getClient().schedule(() -> {
            if (sender.getClient().player != null) dispatch(sender, args);
        });
        return 1;
    }

    private void dispatch(FabricClientCommandSource sender, String[] args){
        if (args.length == 0) {
            help.all(sender);
            return;
        }
        Subcommand subcommand = subcommands.get(args[0].toLowerCase());
        if (subcommand == null) {
            Reply.fail(sender, "There is no /ctml " + args[0] + ".");
            help.all(sender);
            return;
        }
        try {
            subcommand.run(sender, args);
        } catch (Subcommand.UsageException e) {
            Reply.usage(sender, e.getMessage(), e.form);
        } catch (IllegalArgumentException e) {
            Reply.fail(sender, e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            Reply.fail(sender, "/ctml " + args[0] + " went wrong: " + e + ". The log has the rest.");
        }
    }

    private List<String> complete(FabricClientCommandSource sender, String words){
        String[] args = words.split(" ", -1);
        if (args.length == 1) return CommandText.matching(List.copyOf(subcommands.keySet()), args[0]);
        Subcommand subcommand = subcommands.get(args[0].toLowerCase());
        return subcommand == null ? List.of() : subcommand.complete(sender, args);
    }
}
