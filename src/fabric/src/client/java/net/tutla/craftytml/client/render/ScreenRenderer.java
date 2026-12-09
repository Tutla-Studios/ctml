package net.tutla.craftytml.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.net.URI;

/**
 * The client {@link UIRenderer}: opens trees as a {@link CTMLScreen} over the current screen; links go through
 * minecraft's confirm screen.
 */
public final class ScreenRenderer implements UIRenderer {
    /** Screen the next shown tree returns to, if not the current one. */
    private Screen parent;

    /** Opens each tree over whatever screen is showing. */
    public ScreenRenderer(){
        this(null);
    }

    /**
     * Opens the first tree over this screen, later ones over whatever is showing. Use when opening from a screen still
     * being built.
     */
    public ScreenRenderer(Screen parent){
        this.parent = parent;
    }

    @Override
    public void show(String name, DOMTreeElement tree, DOMContext ctx){
        Minecraft client = Minecraft.getInstance();
        CTMLScreen screen = new CTMLScreen(name, tree, parent != null ? parent : client.gui.screen(), ctx);
        parent = null;
        client.execute(() -> client.setScreenAndShow(screen));
    }

    @Override
    public void openLink(String url){
        ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().gui.screen(), URI.create(url));
    }
}
