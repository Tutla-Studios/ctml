package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.CTMLAPI;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** {@code /ctml run <script>}: runs a ui folder script again and opens what it builds as a screen. */
public final class RunCommand extends Subcommand {
    private final Path ui;
    private final ExecutedUIs executed;

    public RunCommand(Path ui, ExecutedUIs executed){
        super("run", "/ctml run <script>", "Runs a script from the ui folder again and opens it as a screen.",
                "script is a file in ctml/ui in your minecraft folder. It is read each time, so an edit shows without a restart.",
                "The script sees you as player, and the tree it builds is not registered.");
        this.ui = ui;
        this.executed = executed;
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length < 2) throw usage("Name the script to run.");
        if (args.length > 2) throw usage("Too many arguments.");
        Path file = ui.resolve(args[1]).normalize();
        if (!file.startsWith(ui)) throw new IllegalArgumentException("A script has to be inside " + ui + ".");
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("There is no script called " + args[1] + " in " + ui + ".");
        }
        DOMTreeElement tree = CTMLAPI.buildUI(file, Map.of("player", sender.getPlayer()));
        if (tree == null) throw new IllegalArgumentException(args[1] + " ran but built no ui. The log has its errors.");
        executed.open(args[1], tree, executed.context(args[1], null, tree, Map.of()));
        Reply.done(sender, "Ran " + args[1] + ".");
    }

    @Override
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        return args.length == 2 ? CommandText.matching(scripts(), args[1]) : List.of();
    }

    /** Scripts in the ui folder. */
    private List<String> scripts(){
        try (Stream<Path> files = Files.list(ui)) {
            return files.filter(Files::isRegularFile).map(file -> file.getFileName().toString()).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }
}
