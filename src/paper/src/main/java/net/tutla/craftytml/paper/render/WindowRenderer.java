package net.tutla.craftytml.paper.render;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.client.render.UIRenderer;
import net.tutla.craftytml.paper.CraftytmlPaper;
import org.bukkit.entity.Player;

/**
 * Server {@link UIRenderer} for one player: opens trees as a window, replacing any open one; links go to their chat.
 */
public record WindowRenderer(Player player) implements UIRenderer {
    @Override
    public void show(String name, DOMTreeElement tree, DOMContext ctx){
        CraftytmlPaper.windows().open(player, name, tree, ctx);
    }

    /**
     * Shows a tree offset right and up from the player's view, facing them. {@code new CTMLWindow.Position(-1.5, 0)}
     * puts it to the left.
     */
    public void show(String name, DOMTreeElement tree, DOMContext ctx, CTMLWindow.Position position){
        CraftytmlPaper.windows().open(player, name, tree, ctx, CTMLWindow.Frame.DEFAULT, position);
    }

    @Override
    public void openLink(String url){
        TextComponent link = new TextComponent(url);
        link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
        player.spigot().sendMessage(link);
    }
}
