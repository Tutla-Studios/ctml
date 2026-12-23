package net.tutla.craftytml.paper.command;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.render.CTMLWindow;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.logging.Level;

public final class Reply {
    private Reply(){}

    public static boolean done(CommandSender sender, String message){
        sender.sendMessage(ChatColor.GREEN + message);
        return true;
    }

    public static boolean fail(CommandSender sender, String message){
        sender.sendMessage(ChatColor.RED + message);
        return true;
    }

    public static boolean usage(CommandSender sender, String problem, String form){
        sender.sendMessage(ChatColor.RED + problem);
        sender.sendMessage(ChatColor.GRAY + "Usage: " + ChatColor.WHITE + form);
        return true;
    }

    public static void heading(CommandSender sender, String text){
        sender.sendMessage(ChatColor.GOLD + text);
    }

    public static void entry(CommandSender sender, String name, String about){
        sender.sendMessage(ChatColor.WHITE + " " + name + ChatColor.GRAY + " - " + about);
    }

    public static String whose(CommandSender sender, Player target){
        return sender == target ? "you" : target.getName();
    }

    public static String reached(int open){
        return open == 0 ? "" : ", in " + open + (open == 1 ? " open ui" : " open uis");
    }

    public static String describe(Location at){
        return (at.getWorld() == null ? "?" : at.getWorld().getName())
                + String.format(" %.1f %.1f %.1f, facing %.0f", at.getX(), at.getY(), at.getZ(), at.getYaw());
    }

    public static boolean show(CommandSender sender, Player target, String name, DOMTreeElement tree, DOMContext ctx,
                               CTMLWindow.Frame frame){
        try {
            CraftytmlPaper.windows().open(target, name, tree, ctx, frame == null ? CTMLWindow.Frame.DEFAULT : frame);
            return true;
        } catch (RuntimeException e) {
            CraftytmlPaper.getPlugin(CraftytmlPaper.class).getLogger()
                    .log(Level.SEVERE, "could not open " + name + " for " + target.getName(), e);
            fail(sender, "Could not open " + name + " for " + target.getName() + ": " + e.getMessage());
            return false;
        }
    }
}
