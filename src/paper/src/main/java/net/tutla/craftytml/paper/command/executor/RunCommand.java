package net.tutla.craftytml.paper.command.executor;

import net.tutla.craftytml.client.CTMLAPI;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.paper.command.Args;
import net.tutla.craftytml.paper.command.Reply;
import net.tutla.craftytml.paper.command.Subcommand;
import net.tutla.craftytml.paper.render.CTMLWindow;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** {@code /ctml run <script> [player]}: re-runs a ui folder script as the player's own ui. */
public final class RunCommand extends Subcommand {
    private final Path ui;

    public RunCommand(Path ui){
        super("run", "/ctml run <script> [player] [--size=] [--scale=]", "Runs a script from the ui folder again, as a ui of that player's own.",
                "script is a file in plugins/CraftyTML/ui.",
                "The script sees the player as player, and the tree it builds is not registered.",
                "--size=480x270 lays it out in that many pixels instead of 320x180, and --scale=2 draws them twice as large.");
        this.ui = ui;
    }

    @Override
    public boolean run(CommandSender sender, String[] args){
        CTMLWindow.Frame[] frame = { null };
        args = Args.withoutSize(sender, args, frame);
        if (args == null) return true;
        if (args.length < 2) return usage(sender, "Name the script to run.");
        if (args.length > 3) return usage(sender, "Too many arguments.");
        Path file = ui.resolve(args[1]).normalize();
        if (!file.startsWith(ui)) return Reply.fail(sender, "A script has to be inside " + ui + ".");
        if (!Files.isRegularFile(file)) return Reply.fail(sender, "There is no script called " + args[1] + " in " + ui + ".");
        Player target = Args.target(sender, args, 2);
        if (target == null) return true;
        DOMTreeElement tree = CTMLAPI.buildUI(file, Map.of("player", target));
        if (tree == null) return Reply.fail(sender, args[1] + " ran but built no ui. The console has its errors.");
        if (!Reply.show(sender, target, args[1], tree, new DOMContext(tree), frame[0])) return true;
        return Reply.done(sender, "Ran " + args[1] + " for " + Reply.whose(sender, target) + ".");
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args){
        String typed = args[args.length - 1];
        if (args.length > 2 && typed.startsWith("-")) return Args.matching(Args.SIZES, typed);
        args = Args.withoutOptions(args);
        return switch (args.length - 1) {
            case 1 -> Args.matching(scripts(), typed);
            case 2 -> Args.matching(Args.players(), typed);
            default -> List.of();
        };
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
