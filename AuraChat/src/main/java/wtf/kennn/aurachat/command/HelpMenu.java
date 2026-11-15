package wtf.kennn.aurachat.command;

import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import wtf.kennn.aurachat.message.Messages;

public final class HelpMenu {
    private final Messages messages;

    public HelpMenu(Messages messages) {
        this.messages = messages;
    }

    public void show(CommandSender sender) {
        sender.sendMessage(messages.configured("help.border", "&8&m----------------------------------------"));
        sender.sendMessage(messages.configured("help.title", "&6&lAuraChat &8| &eCommand Help"));
        entry(sender, null, "/aurachat help", "Show this help menu.");
        entry(sender, "aurachat.msg", "/msg <player> <message>", "Send a private message. Aliases: /tell, /w.");
        entry(sender, "aurachat.msg", "/reply <message>", "Reply to your last conversation. Alias: /r.");
        entry(sender, "aurachat.ignore", "/ignore <player>", "Toggle ignoring an online player.");
        entry(sender, "aurachat.moderate", "/mute <player>", "Mute an online player until unmuted.");
        entry(sender, "aurachat.moderate", "/unmute <player>", "Allow a muted player to chat again.");
        entry(sender, "aurachat.admin", "/chat lock", "Toggle the public chat lock.");
        entry(sender, "aurachat.admin", "/chat clear", "Clear chat for all online players.");
        entry(sender, "aurachat.admin", "/aurachat reload", "Reload the configuration.");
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
