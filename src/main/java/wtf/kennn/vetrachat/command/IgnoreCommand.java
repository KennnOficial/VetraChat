package wtf.kennn.vetrachat.command;

import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class IgnoreCommand implements CommandExecutor, TabCompleter {
    private final PlayerState state;
    private final Messages messages;

    public IgnoreCommand(PlayerState state, Messages messages) {
        this.state = state;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.tell(sender, "players-only");
            return true;
        }
        if (!messages.allowed(sender, "vetrachat.ignore")) {
            return true;
        }
        if (args.length != 1) {
            messages.tell(sender, "usage-ignore");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null || !player.canSee(target)) {
            messages.tell(sender, "not-online");
            return true;
        }
        if (target.equals(player)) {
            messages.tell(sender, "self");
            return true;
        }
        boolean ignoring = state.toggleIgnore(player.getUniqueId(), target.getUniqueId());
        state.save();
        messages.tell(player, ignoring ? "ignore-on" : "ignore-off");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !sender.hasPermission("vetrachat.ignore")) {
            return List.of();
        }
        return CommandSuggestions.players(sender, args[0]);
    }
}
