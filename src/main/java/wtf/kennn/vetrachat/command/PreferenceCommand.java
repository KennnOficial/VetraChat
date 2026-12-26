package wtf.kennn.vetrachat.command;

import java.util.List;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class PreferenceCommand implements CommandExecutor, TabCompleter {
    private final PlayerState state;
    private final Messages messages;
    private final boolean mentions;

    public PreferenceCommand(PlayerState state, Messages messages, boolean mentions) {
        this.state = state;
        this.messages = messages;
        this.mentions = mentions;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.tell(sender, "players-only");
            return true;
        }
        if (!messages.allowed(sender, mentions ? "vetrachat.mentions" : "vetrachat.msgtoggle")) return true;
        if (args.length != 0) {
            messages.tell(sender, mentions ? "usage-mentions" : "usage-msgtoggle");
            return true;
        }
        boolean disabled = mentions ? state.toggleMentions(player.getUniqueId()) : state.togglePrivate(player.getUniqueId());
        state.save();
        messages.tell(sender, (mentions ? "mentions-" : "private-") + (disabled ? "off" : "on"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return List.of();
    }
}
