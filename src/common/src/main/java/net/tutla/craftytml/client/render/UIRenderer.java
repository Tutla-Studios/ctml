package net.tutla.craftytml.client.render;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;

/**
 * Shows a tree; the only platform-specific part. Pass it a tree from {@code CTMLAPI} or {@link UIRegistry} and its
 * {@link DOMContext}:
 * <ul>
 * <li>Fabric: {@code ScreenRenderer} opens a {@code CTMLScreen}, and {@code HologramRenderer} stands it in the world for
 * this client only;
 * <li>Paper/Spigot: {@code WindowRenderer} opens a window for one player, and {@code HologramRenderer} stands it in the
 * world for everyone.
 * </ul>
 */
public interface UIRenderer {
    /** Shows a tree, replacing what this renderer currently shows. */
    void show(String name, DOMTreeElement tree, DOMContext ctx);

    /** Offers the viewer a link, however the platform can. */
    void openLink(String url);
}
