package wtf.kennn.vetrachat.command;

import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import wtf.kennn.vetrachat.message.Messages;

public final class HelpMenu {
    private final Messages messages;

    public HelpMenu(Messages messages) {
        this.messages = messages;
    }

    public void show(CommandSender sender) {
        sender.sendMessage(messages.configured("help.border", "&8&m----------------------------------------"));
        sender.sendMessage(messages.configured("help.title", "&6&lVetraChat &8| &eCommand Help"));
        entry(sender, null, "/channels", "Open your channel selector.");
        entry(sender, "vetrachat.admin", "/vchat admin", "Open channel and configuration menus.");
        entry(sender, null, "/vetrachat help", "Show this help menu.");
        entry(sender, "vetrachat.channel.global", "/channel <channel>", "Select your chat channel. Alias: /ch.");
        entry(sender, "vetrachat.channel.staff", "/staffchat [message]", "Toggle staff chat or send one message. Alias: /sc.");
        entry(sender, "vetrachat.msgtoggle", "/msgtoggle", "Toggle private messages.");
        entry(sender, "vetrachat.mentions", "/mentions", "Toggle mention notifications.");
        entry(sender, "vetrachat.msg", "/msg <player> <message>", "Send a private message. Aliases: /tell, /w.");
        entry(sender, "vetrachat.msg", "/reply <message>", "Reply to your last conversation. Alias: /r.");
        entry(sender, "vetrachat.ignore", "/ignore <player>", "Toggle ignoring an online player.");
        entry(sender, "vetrachat.moderate", "/mute <player> [duration|permanent] [reason]", "Mute a player, even while offline.");
        entry(sender, "vetrachat.moderate", "/unmute <player>", "Allow a muted player to chat again.");
        entry(sender, "vetrachat.moderate", "/mutehistory <player>", "Show a player's past mutes.");
        entry(sender, "vetrachat.socialspy", "/socialspy", "Toggle reading other players' private messages.");
        entry(sender, "vetrachat.admin", "/chat lock", "Toggle the public chat lock.");
        entry(sender, "vetrachat.admin", "/chat clear", "Clear chat for all online players.");
        entry(sender, "vetrachat.admin", "/vetrachat reload", "Reload the configuration.");
        sender.sendMessage(messages.configured("help.border", "&8&m----------------------------------------"));
    }

    private void entry(CommandSender sender, String permission, String command, String description) {
        if (permission != null && !sender.hasPermission(permission)) {
            return;
        }
        messages.sendTemplate(sender, "help.entry", "&6{command} &8- &7{description}", Map.of(
                "command", Component.text(command),
                "description", Component.text(description)));
    }
}
