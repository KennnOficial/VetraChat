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
        sender.sendMessage(messages.configured(sender, "help.border"));
        sender.sendMessage(messages.configured(sender, "help.title"));
        entry(sender, null, "channels");
        entry(sender, "vetrachat.admin", "admin");
        entry(sender, null, "help");
        entry(sender, "vetrachat.channel.global", "channel");
        entry(sender, "vetrachat.channel.staff", "staffchat");
        entry(sender, "vetrachat.msgtoggle", "msgtoggle");
        entry(sender, "vetrachat.mentions", "mentions");
        entry(sender, "vetrachat.msg", "msg");
        entry(sender, "vetrachat.msg", "reply");
        entry(sender, "vetrachat.ignore", "ignore");
        entry(sender, "vetrachat.moderate", "mute");
        entry(sender, "vetrachat.moderate", "unmute");
        entry(sender, "vetrachat.moderate", "mutehistory");
        entry(sender, "vetrachat.socialspy", "socialspy");
        entry(sender, null, "chatgames");
        entry(sender, "vetrachat.admin", "chatgames-admin");
        entry(sender, "vetrachat.admin", "chat-lock");
        entry(sender, "vetrachat.admin", "chat-clear");
        entry(sender, "vetrachat.admin", "reload");
        sender.sendMessage(messages.configured(sender, "help.border"));
    }

    private void entry(CommandSender sender, String permission, String command) {
        if (permission != null && !sender.hasPermission(permission)) {
            return;
        }
        String[] parts = messages.text(sender, "help.commands." + command).split(" :: ", 2);
        messages.sendTemplate(sender, "help.entry", Map.of(
                "command", Component.text(parts[0]),
                "description", Component.text(parts.length > 1 ? parts[1] : "")));
    }
}
