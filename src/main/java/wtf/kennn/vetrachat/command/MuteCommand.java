package wtf.kennn.vetrachat.command;

import java.util.List;
import java.util.Arrays;
import java.util.Map;
import net.kyori.adventure.text.Component;
import wtf.kennn.vetrachat.moderation.MuteDuration;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.moderation.StaffAlerts;
import wtf.kennn.vetrachat.storage.MuteHistory;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class MuteCommand implements CommandExecutor, TabCompleter {
    private final PlayerState state;
    private final Messages messages;
    private final MuteHistory history;
    private final StaffAlerts alerts;
    private final boolean mute;

    public MuteCommand(PlayerState state, Messages messages, MuteHistory history, StaffAlerts alerts, boolean mute) {
        this.state = state;
        this.messages = messages;
        this.history = history;
        this.alerts = alerts;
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
        OfflinePlayer target = KnownPlayers.find(args[0]);
        if (target == null) {
            messages.tell(sender, "unknown-player");
            return true;
        }
        Player online = target.getPlayer();
        // Offline permissions are unknown; MuteListener lifts the mute on join if the player turns out to be exempt.
        if (mute && (online == null ? target.isOp() : online.hasPermission("vetrachat.mute.exempt"))) {
            messages.tell(sender, "exempt");
            return true;
        }
        if (!mute && !state.isMuted(target.getUniqueId())) {
            messages.tell(sender, "not-muted");
            return true;
        }
        String name = target.getName() == null ? args[0] : target.getName();
        long now = System.currentTimeMillis();
        long expires = 0;
        String reason = "No reason provided.";
        if (mute) {
            if (args.length > 1) {
                try {
                    if (!args[1].equalsIgnoreCase("permanent")) {
                        expires = Math.addExact(now, MuteDuration.milliseconds(args[1]));
                    }
                } catch (IllegalArgumentException | ArithmeticException exception) {
                    messages.tell(sender, "invalid-duration");
                    return true;
                }
                if (args.length > 2) reason = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            }
            state.muteUntil(target.getUniqueId(), expires, reason);
            if (online == null) state.markOfflineMute(target.getUniqueId());
            else messages.sendTemplate(online, "messages.mute-details", "{prefix}&cMuted: {reason}", Map.of(
                    "reason", Component.text(reason),
                    "duration", Component.text(MuteDuration.format(expires, now))));
        } else {
            state.setMuted(target.getUniqueId(), false);
        }
        state.save();
        history.add(target.getUniqueId(), new MuteHistory.Entry(mute, now, sender.getName(), expires, mute ? reason : ""));
        if (online != null) messages.tell(online, mute ? "muted" : "unmuted");
        messages.tell(sender, "updated");
        alerts.send(mute ? "alert-mute" : "alert-unmute", Map.of(
                "staff", Component.text(sender.getName()),
                "player", Component.text(name),
                "duration", Component.text(MuteDuration.format(expires, now)),
                "reason", Component.text(reason)), sender);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("vetrachat.moderate")) {
            return List.of();
        }
        if (mute && args.length == 2) {
            return CommandSuggestions.matching(List.of("10m", "1h", "1d", "7d", "permanent"), args[1]);
        }
        if (args.length != 1) {
            return List.of();
        }
        return CommandSuggestions.players(sender, args[0]);
    }
}
