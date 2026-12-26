package wtf.kennn.vetrachat.command;

import java.util.List;
import java.util.Arrays;
import java.util.Map;
import net.kyori.adventure.text.Component;
import wtf.kennn.vetrachat.moderation.MuteDuration;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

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
        if (!messages.allowed(sender, "vetrachat.moderate")) {
            return true;
        }
        if (args.length < 1 || (!mute && args.length != 1)) {
            messages.tell(sender, mute ? "usage-mute" : "usage-unmute");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            messages.tell(sender, "not-online");
            return true;
        }
        if (mute && target.hasPermission("vetrachat.mute.exempt")) {
            messages.tell(sender, "exempt");
            return true;
        }
        if (mute) {
            long expires = 0;
            String reason = "No reason provided.";
            if (args.length > 1) {
                try {
                    if (!args[1].equalsIgnoreCase("permanent")) {
                        expires = Math.addExact(System.currentTimeMillis(), MuteDuration.milliseconds(args[1]));
                    }
                } catch (IllegalArgumentException | ArithmeticException exception) {
                    messages.tell(sender, "invalid-duration");
                    return true;
                }
                if (args.length > 2) reason = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            }
            state.muteUntil(target.getUniqueId(), expires, reason);
            messages.sendTemplate(target, "messages.mute-details", "{prefix}&cMuted: {reason}", Map.of(
                    "reason", Component.text(reason),
                    "duration", Component.text(args.length > 1 ? args[1] : "permanent")));
        } else {
            state.setMuted(target.getUniqueId(), false);
        }
        state.save();
        messages.tell(target, mute ? "muted" : "unmuted");
        messages.tell(sender, "updated");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !sender.hasPermission("vetrachat.moderate")) {
            return List.of();
        }
        return CommandSuggestions.players(sender, args[0]);
    }
}
