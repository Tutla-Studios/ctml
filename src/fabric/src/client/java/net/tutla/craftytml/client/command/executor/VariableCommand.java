package net.tutla.craftytml.client.command.executor;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.tutla.craftytml.client.command.ExecutedUIs;

import java.util.List;
import java.util.Map;

/** {@code /ctml variable list|put|remove [name] [variable] [value]}: variables of screens, huds and holograms. */
public final class VariableCommand extends StoreCommand {
    public VariableCommand(ExecutedUIs executed){
        super("variable", " = ", "/ctml variable list|put|remove [name] [variable] [value]",
                "Lists, sets or clears the variables of a ui.", executed,
                "put <name> <variable> <value>: the value is the rest of the line.",
                "remove <name> <variable>, and list [name] for one ui or all of them.",
                "Whatever is open under the name changes straight away, and whatever is opened under it later has them too.",
                "Screens, huds and holograms put up by a Tums script are reached the same way.");
    }

    @Override Map<String, ?> entries(String name){ return executed.variables(name); }
    @Override int put(String name, String key, String value){ return executed.putVariable(name, key, value); }
    @Override boolean remove(String name, String key){ return executed.removeVariable(name, key); }

    @Override
    String putMessage(String name, String key, String value){
        return "Set " + key + " on " + name + " to \"" + value + "\"";
    }

    /** Suggests the current value for editing. */
    @Override
    List<String> values(FabricClientCommandSource sender, String name, String key){
        Object now = executed.variables(name).get(key);
        return now == null ? List.of() : List.of(String.valueOf(now));
    }
}
