package net.tutla.craftytml.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.tutla.craftytml.client.command.CTMLCommand;
import net.tutla.craftytml.client.command.ExecutedUIs;
import net.tutla.craftytml.client.demo.Demo;
import net.tutla.craftytml.client.demo.DemoHUD;
import net.tutla.craftytml.client.demo.FabricDemo;
import net.tutla.craftytml.client.render.CTMLHolograms;
import net.tutla.craftytml.client.render.CTMLTextures;
import net.tutla.craftytml.client.tums.FabricCtmlActions;
import net.tutla.craftytml.client.tusan.CTMLTusan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Fabric client entry point. Runs every script in {@code ctml/ui} in the game folder through {@code CTMLAPI} into the
 * {@code UIRegistry}, and starts drawing {@link #holograms()}.
 */
public class CraftytmlClient implements ClientModInitializer {
    Path gameDir = FabricLoader.getInstance().getGameDir();
    Path ctmlDir = gameDir.resolve("ctml/ui");

    private static final CTMLHolograms holograms = new CTMLHolograms();

    /** Holograms in the world, used by {@link net.tutla.craftytml.client.render.HologramRenderer}. */
    public static CTMLHolograms holograms(){
        return holograms;
    }

    @Override
    public void onInitializeClient() {
        resolveCTMLDir();
        CTMLTusan.init();

        CTMLAPI.runAllScripts(ctmlDir); // run and register all client ones

        forgetTextureSizesOnReload();
        holograms.start();
        ExecutedUIs executed = new ExecutedUIs();
        FabricCtmlActions.install(ctmlDir, executed);
        CTMLCommand.register(ctmlDir, executed);

        if (Demo.doDemo){
            FabricDemo.openIntroOnMainMenu(); // swap for FabricDemo.openFirstUIOnMainMenu() to get the full demo
            DemoHUD.addFpsCounterHud();
        }
    }

    public static void forgetTextureSizesOnReload(){
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                Identifier.fromNamespaceAndPath("craftytml", "texture-sizes"),
                new SimpleReloadListener<Void>() {
                    @Override
                    protected Void prepare(PreparableReloadListener.SharedState state){
                        return null;
                    }

                    @Override
                    protected void apply(Void nothing, PreparableReloadListener.SharedState state){
                        CTMLTextures.forget();
                    }
                });
    }

    public void resolveCTMLDir(){
        try {
            Files.createDirectories(ctmlDir);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
