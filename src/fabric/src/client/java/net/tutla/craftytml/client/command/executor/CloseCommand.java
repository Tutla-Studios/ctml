package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.command.Subcommand;
import net.tutla.craftytml.client.render.CTMLScreen;

/** {@code /ctml close}: closes the open screen. */
public final class CloseCommand extends Subcommand {
    public CloseCommand(){
        super("close", "/ctml close", "Closes the screen that is open.",
                "Chat is a screen too, so this is for a button: {\"done\":\"ctml close\"}. Escape closes one as well.");
    }

    @Override
    public void run(FabricClientCommandSource sender, String[] args){
        if (args.length > 1) throw usage("Too many arguments.");
        if (!(sender.getClient().gui.screen() instanceof CTMLScreen screen)) {
            throw new IllegalArgumentException("You have no ctml screen open.");
        }
        screen.onClose();
    }
}
