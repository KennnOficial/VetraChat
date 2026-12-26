package wtf.kennn.vetrachat.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.chat.ChannelService;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class ChannelCommand implements CommandExecutor, TabCompleter {
    private final ChannelService channels;
    private final PlayerState state;
    private final Messages messages;

    public ChannelCommand(ChannelService channels, PlayerState state, Messages messages) {
        this.channels = channels;
        this.state = state;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.tell(sender, "players-only");
            return true;
        }
        boolean staff = command.getName().equals("staffchat");
        if (staff && args.length > 0) {
            if (!channels.available(player, "staff")) {
                messages.tell(sender, "no-permission");
                return true;
            }
            String previous = state.channel(player.getUniqueId());
            try {
                state.channel(player.getUniqueId(), "staff");
                player.chat(String.join(" ", args));
            } finally {
                state.channel(player.getUniqueId(), previous);
            }
            return true;
        }
        String channel;
        if (staff) {
            channel = state.channel(player.getUniqueId()).equals("staff") ? "global" : "staff";
        } else if (args.length == 1) {
            channel = args[0].toLowerCase(Locale.ROOT);
        } else {
            String available = String.join("|", channels.ids().stream()
                    .filter(id -> channels.available(player, id)).toList());
            messages.sendTemplate(sender, "messages.usage-channel", "usage-channel",
                    Map.of("channels", Component.text(available)));
            return true;
        }
        if (!channels.available(player, channel)) {
            messages.tell(sender, "channel-unavailable");
            return true;
        }
        state.channel(player.getUniqueId(), channel);
        state.save();
        String key = messages.has("channel-" + channel) ? "channel-" + channel : "channel-selected";
        messages.sendTemplate(sender, "messages." + key, key, Map.of("channel", Component.text(channels.name(channel))));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1 || command.getName().equals("staffchat")) return List.of();
        return CommandSuggestions.matching(channels.ids().stream()
                .filter(channel -> channels.available(player, channel)).toList(), args[0]);
    }
}
