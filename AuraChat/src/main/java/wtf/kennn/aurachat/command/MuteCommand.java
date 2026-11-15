package wtf.kennn.aurachat.command;

import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.aurachat.message.Messages;
import wtf.kennn.aurachat.storage.PlayerState;

public final class MuteCommand implements CommandExecutor, TabCompleter {
    private final PlayerState state;
    private final Messages messages;
    private final boolean mute;

    public MuteCommand(PlayerState state, Messages messages, boolean mute) {
        this.state = state;
        this.messages = messages;
        this.mute = mute;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!messages.allowed(sender, "aurachat.moderate")) {
            return true;
        }
        if (args.length != 1) {
            messages.tell(sender, mute ? "usage-mute" : "usage-unmute");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            messages.tell(sender, "not-online");
            return true;
        }
        if (mute && target.hasPermission("aurachat.mute.exempt")) {
            messages.tell(sender, "exempt");
            return true;
        }
        state.setMuted(target.getUniqueId(), mute);
        state.save();
        messages.tell(target, mute ? "muted" : "unmuted");
        messages.tell(sender, "updated");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !sender.hasPermission("aurachat.moderate")) {
            return List.of();
        }
        return CommandSuggestions.players(sender, args[0]);
    }
}
