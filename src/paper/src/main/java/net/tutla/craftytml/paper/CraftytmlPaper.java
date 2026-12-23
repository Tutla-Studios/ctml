package net.tutla.craftytml.paper;

import net.tutla.craftytml.client.CTMLAPI;
import net.tutla.craftytml.client.tums.CtmlActions;
import net.tutla.craftytml.client.tums.CtmlEffect;
import net.tutla.craftytml.client.tusan.CTMLTusan;
import net.tutla.craftytml.paper.command.CTMLCommand;
import net.tutla.craftytml.paper.command.ExecutedUIs;
import net.tutla.craftytml.paper.render.CTMLHolograms;
import net.tutla.craftytml.paper.render.CTMLWindowListener;
import net.tutla.craftytml.paper.render.CTMLWindows;
import net.tutla.craftytml.paper.render.WindowRenderer;
import net.tutla.craftytml.paper.tums.PaperCtmlActions;
import net.tutla.tums.tusan.MinecraftEnvironment;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Spigot/Paper/Bukkit entry point. Runs every script in {@code plugins/CraftyTML/ui} through {@code CTMLAPI} into the
 * {@code UIRegistry}, like the Fabric client, and adds {@link WindowRenderer} (per player) and {@code HologramRenderer}
 * (in the world). The {@code /ctml} command is {@link CTMLCommand}.
 */
public final class CraftytmlPaper extends JavaPlugin {
    private static CTMLWindows windows;
    private static CTMLHolograms holograms;

    /** Windows that {@link WindowRenderer} opens trees in. */
    public static CTMLWindows windows(){
        if (windows == null) throw new IllegalStateException("CraftyTML is not enabled");
        return windows;
    }

    /** Holograms in the world, used by {@code HologramRenderer}. */
    public static CTMLHolograms holograms(){
        if (holograms == null) throw new IllegalStateException("CraftyTML is not enabled");
        return holograms;
    }

    @Override
    public void onEnable(){
        Path ui = getDataFolder().toPath().resolve("ui").toAbsolutePath().normalize();
        try {
            Files.createDirectories(ui);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        CTMLAPI.setEnvironment(MinecraftEnvironment.SERVER);
        CTMLTusan.init();
        CTMLAPI.runAllScripts(ui);

        windows = new CTMLWindows(this);
        windows.start();
        holograms = new CTMLHolograms(this);
        holograms.start();
        getServer().getPluginManager().registerEvents(new CTMLWindowListener(windows, holograms), this);

        ExecutedUIs executed = new ExecutedUIs();
        // tums runs its scripts a tick after every plugin is enabled, so they can already use the effect
        CtmlActions.install(new PaperCtmlActions(this, ui, executed));
        CtmlEffect.register();

        PluginCommand command = getCommand("ctml");
        if (command != null) {
            CTMLCommand ctml = new CTMLCommand(ui, executed);
            command.setExecutor(ctml);
            command.setTabCompleter(ctml);
        }
    }

    @Override
    public void onDisable(){
        if (windows != null) windows.shutdown();
        if (holograms != null) holograms.shutdown();
        windows = null;
        holograms = null;
    }
}
