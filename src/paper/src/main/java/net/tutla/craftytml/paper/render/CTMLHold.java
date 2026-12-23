package net.tutla.craftytml.paper.render;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.render.CTMLDrag;
import net.tutla.craftytml.client.render.CTMLEvents;
import net.tutla.craftytml.client.render.CTMLScroll;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * A draggable box or scrollbar thumb a player picked up with a click; it follows their look until the next click.
 * Servers never see the release, so a drag is two clicks.
 */
final class CTMLHold {
    private final CTMLDrag.Grip box;
    private final CTMLScroll.Grip bar;

    private CTMLHold(CTMLDrag.Grip box, CTMLScroll.Grip bar){
        this.box = box;
        this.bar = bar;
    }

    static CTMLHold of(CTMLDrag.Grip box){
        return box == null ? null : new CTMLHold(box, null);
    }

    static CTMLHold of(CTMLScroll.Grip bar){
        return bar == null ? null : new CTMLHold(null, bar);
    }

    /** Moves the held item to a layout point; a box also fires its DRAG callback. */
    void follow(Plugin plugin, Player player, DOMContext ctx, double x, double y){
        if (bar != null) {
            bar.follow(x, y);
            return;
        }
        box.follow(x, y);
        CTMLClicks.fire(plugin, player, () -> CTMLEvents.drag(ctx, box.element()));
    }
}
