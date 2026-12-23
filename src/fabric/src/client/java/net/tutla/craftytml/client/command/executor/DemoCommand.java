package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.command.Reply;
import net.tutla.craftytml.client.command.Subcommand;
import net.tutla.craftytml.client.demo.DemoIntro;
import net.tutla.craftytml.client.render.ScreenRenderer;

import java.nio.file.Path;

/** {@code /ctml demo}: opens the intro as a screen; its button opens the full demo. */
public final class DemoCommand extends Subcommand {
    private final Path ui;

    public DemoCommand(Path ui){
        super("demo", "/ctml demo", "Shows the intro, and the full demo from its button.",
                "Needs intro.ctml and demo_screen.ctml in the ui folder.");
        this.ui = ui;
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length > 1) throw usage("Too many arguments.");
        if (!DemoIntro.open(new ScreenRenderer())) throw missing(ui);
        Reply.done(sender, "Opened the demo.");
    }

    static IllegalArgumentException missing(Path ui){
        return new IllegalArgumentException(DemoIntro.INTRO_UI + " is not loaded. Put it in " + ui + " and restart.");
    }
}
