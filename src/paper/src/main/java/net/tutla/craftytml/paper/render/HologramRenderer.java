package net.tutla.craftytml.paper.render;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.UIRenderer;
import net.tutla.craftytml.paper.CraftytmlPaper;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * {@link UIRenderer} for holograms: shows a tree at a location for everyone, replacing what it showed before. Links go
 * to the chat of the last clicker.
 *
 * <p>Each tree uses its shown name as the id, unless the renderer has its own id; then everything replaces under that
 * id, so a button can switch the ui in place.
 */
public final class HologramRenderer implements UIRenderer {
    private final Location location;
    private final String id;
    private final CTMLHologram.Settings settings;
    /** Id of the last hologram shown, replaced by the next. */
    private String shown;

    /** Uses each tree's shown name as the id. */
    public HologramRenderer(Location location){
        this(location, null);
    }

    /** Uses one id, each tree replacing the last. */
    public HologramRenderer(Location location, String id){
        this(location, id, CTMLHologram.Settings.DEFAULT);
    }

    /** Same, with settings. Always shared, whatever the settings say. */
    public HologramRenderer(Location location, String id, CTMLHologram.Settings settings){
        this.location = location.clone();
        this.id = id;
        this.settings = settings.withPerPlayer(false);
    }

    @Override
    public void show(String name, DOMTreeElement tree, DOMContext ctx){
        String standing = id != null ? id : name;
        CTMLHolograms holograms = CraftytmlPaper.holograms();
        if (shown != null && !shown.equals(standing)) holograms.remove(shown);
        holograms.spawn(standing, location, tree, ctx, settings);
        shown = standing;
    }

    @Override
    public void openLink(String url){
        CTMLHologram hologram = shown == null ? null : CraftytmlPaper.holograms().get(shown);
        Player presser = hologram == null ? null : hologram.presser();
        if (presser == null) return;
        TextComponent link = new TextComponent(url);
        link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
        presser.spigot().sendMessage(link);
    }
}
