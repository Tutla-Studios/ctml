package net.tutla.craftytml.client.command;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What the client's {@code /ctml} says in chat, coloured as a server's does. */
public final class Reply {
    private Reply(){}

    public static void done(FabricClientCommandSource sender, String message){
        sender.sendFeedback(text(message, ChatFormatting.GREEN));
    }

    public static void fail(FabricClientCommandSource sender, String message){
        sender.sendFeedback(text(message, ChatFormatting.RED));
    }

    public static void usage(FabricClientCommandSource sender, String problem, String form){
        fail(sender, problem);
        sender.sendFeedback(text("Usage: ", ChatFormatting.GRAY).append(text(form, ChatFormatting.WHITE)));
    }

    public static void heading(FabricClientCommandSource sender, String text){
        sender.sendFeedback(text(text, ChatFormatting.GOLD));
    }

    public static void entry(FabricClientCommandSource sender, String name, String joiner, String about){
        sender.sendFeedback(text(" " + name, ChatFormatting.WHITE).append(text(joiner, ChatFormatting.GRAY))
                .append(text(about, ChatFormatting.GRAY)));
    }

    public static void line(FabricClientCommandSource sender, String text){
        sender.sendFeedback(text(text, ChatFormatting.GRAY));
    }

    private static MutableComponent text(String text, ChatFormatting colour){
        return Component.literal(text).withStyle(colour);
    }
}
