package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.command.CommandText;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;
import net.tutla.craftytml.client.CraftytmlClient;
import net.tutla.craftytml.client.render.UIRegistry;

import java.nio.file.Path;
import java.util.List;

/** {@code /ctml list [registered|running]}: registered uis, or what is showing now. */
public final class ListCommand extends Subcommand {
    private final Path ui;
    private final ExecutedUIs executed;

    public ListCommand(Path ui, ExecutedUIs executed){
        super("list", "/ctml list [registered|running]", "Lists the registered uis and what is showing now.",
                "registered: the uis loaded from the ui folder or registered from java or a Tums script.",
                "running: the open screen, the huds and the holograms, by name.",
                "With neither, both.");
        this.ui = ui;
        this.executed = executed;
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length > 2) throw usage("list takes at most one of registered or running.");
        switch (args.length == 2 ? args[1].toLowerCase() : "both") {
            case "registered" -> registered(sender);
            case "running" -> running(sender);
            case "both" -> {
                registered(sender);
                running(sender);
            }
            default -> throw usage(args[1] + " is not registered or running.");
        }
    }

    @Override
    public List<String> complete(FabricClientCommandSource sender, String[] args){
        return args.length == 2 ? CommandText.matching(List.of("registered", "running"), args[1]) : List.of();
    }

    private void registered(FabricClientCommandSource sender){
        if (UIRegistry.isEmpty()) {
            Reply.fail(sender, "No uis are registered. Put .ctml files in " + ui + " and restart.");
            return;
        }
        Reply.heading(sender, "Registered uis (" + UIRegistry.getAllNames().size() + "):");
        Reply.line(sender, " " + String.join(", ", UIRegistry.getAllNames()));
    }

    private void running(FabricClientCommandSource sender){
        String screen = executed.open();
        boolean holograms = !CraftytmlClient.holograms().all().isEmpty();
        if (screen == null && executed.huds().isEmpty() && !holograms) {
            Reply.fail(sender, "Nothing is showing.");
            return;
        }
        if (screen != null) Reply.heading(sender, "Screen: " + screen);
        if (!executed.huds().isEmpty()) {
            Reply.heading(sender, "Huds (" + executed.huds().size() + "):");
            Reply.line(sender, " " + String.join(", ", executed.huds().keySet()));
        }
        if (holograms) HologramCommand.list(sender);
    }
}
