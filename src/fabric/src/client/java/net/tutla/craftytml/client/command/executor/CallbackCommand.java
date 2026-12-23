package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.tutla.craftytml.client.command.ExecutedUIs;

import java.util.List;
import java.util.Map;

/** {@code /ctml callback list|put|remove [name] [callback] [command]}: callback commands of screens and holograms. */
public final class CallbackCommand extends StoreCommand {
    public CallbackCommand(ExecutedUIs executed){
        super("callback", " runs /", "/ctml callback list|put|remove [name] [callback] [command]",
                "Lists, sets or clears the callback commands of a ui.", executed,
                "put <name> <callback> <command>: you run the command, as if you had typed it. {player} in it is your name.",
                "remove <name> <callback>, and list [name] for one ui or all of them.",
                "Only a press runs the command, never a hover.");
    }

    @Override Map<String, ?> entries(String name){ return executed.callbacks(name); }
    @Override int put(String name, String key, String value){ return executed.putCallback(name, key, value); }
    @Override boolean remove(String name, String key){ return executed.removeCallback(name, key); }

    @Override
    String putMessage(String name, String key, String value){
        return "Pressing " + key + " on " + name + " now runs /" + shown(value);
    }

    /** Strips a leading slash; the joiner adds one. */
    @Override
    String shown(Object value){
        String command = String.valueOf(value);
        return command.startsWith("/") ? command.substring(1) : command;
    }

    /** The commands you can run here. */
    @Override
    List<String> values(FabricClientCommandSource sender, String name, String key){
        ClientPacketListener connection = sender.getClient().getConnection();
        if (connection == null) return List.of();
        return connection.commandSuggestions().parse("", connection.getSuggestionsProvider()).parseResults().getContext()
                .getRootNode().getChildren().stream().map(node -> "/" + node.getName()).sorted().toList();
    }
}
