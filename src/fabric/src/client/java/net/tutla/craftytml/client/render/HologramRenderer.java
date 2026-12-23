package net.tutla.craftytml.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.tutla.craftytml.client.CraftytmlClient;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;

import java.net.URI;

/**
 * The client {@link UIRenderer} for holograms: shows a tree in the world or attached to a player, replacing what it showed before.
 * Only this client sees it. Links go through minecraft's confirm screen.
 *
 * <p>Each tree uses its shown name as the id, unless the renderer has its own id; then everything replaces under that
 * id, so a button can switch the ui in place.
 */
public final class HologramRenderer implements UIRenderer {
    /** Where it stands, or null if it is attached to a player instead. */
    private final CTMLHologram.Place place;
    private final Attachment attachment;
    private final String id;
    private final CTMLHologram.Settings settings;
    /** Id of the last hologram shown, replaced by the next. */
    private String shown;

    /** Uses each tree's shown name as the id. */
    public HologramRenderer(CTMLHologram.Place place){
        this(place, null);
    }

    /** Uses one id, each tree replacing the last. */
    public HologramRenderer(CTMLHologram.Place place, String id){
        this(place, id, CTMLHologram.Settings.DEFAULT);
    }

    /** Same, with settings. */
    public HologramRenderer(CTMLHologram.Place place, String id, CTMLHologram.Settings settings){
        this(place, null, id, settings);
    }

    /** Attaches it to a player, turning to face the camera. Uses each tree's shown name as the id. */
    public HologramRenderer(Attachment attachment){
        this(attachment, null);
    }

    /** Same, with one id, each tree replacing the last. */
    public HologramRenderer(Attachment attachment, String id){
        this(attachment, id, CTMLHologram.Settings.DEFAULT.withFacing(CTMLHologram.Facing.CAMERA));
    }

    /** Same, with settings. */
    public HologramRenderer(Attachment attachment, String id, CTMLHologram.Settings settings){
        this(null, attachment, id, settings);
    }

    private HologramRenderer(CTMLHologram.Place place, Attachment attachment, String id, CTMLHologram.Settings settings){
        this.place = place;
        this.attachment = attachment;
        this.id = id;
        this.settings = settings;
    }

    @Override
    public void show(String name, DOMTreeElement tree, DOMContext ctx){
        String standing = id != null ? id : name;
        CTMLHolograms holograms = CraftytmlClient.holograms();
        if (shown != null && !shown.equals(standing)) holograms.remove(shown);
        if (attachment != null) holograms.spawn(standing, attachment, tree, ctx, settings);
        else holograms.spawn(standing, place, tree, ctx, settings);
        shown = standing;
    }

    @Override
    public void openLink(String url){
        ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().gui.screen(), URI.create(url));
    }
}
