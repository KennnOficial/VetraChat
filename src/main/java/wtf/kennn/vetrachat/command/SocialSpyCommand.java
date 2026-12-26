package wtf.kennn.vetrachat.command;

import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class SocialSpyCommand implements CommandExecutor, TabCompleter {
    private final PlayerState state;
    private final Messages messages;

    public SocialSpyCommand(PlayerState state, Messages messages) {
        this.state = state;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.tell(sender, "players-only");
            return true;
        }
        if (!messages.allowed(sender, "vetrachat.socialspy")) return true;
        boolean enabled = state.toggleSocialSpy(player.getUniqueId());
        state.save();
        messages.tell(sender, enabled ? "spy-on" : "spy-off");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return List.of();
    }
}
