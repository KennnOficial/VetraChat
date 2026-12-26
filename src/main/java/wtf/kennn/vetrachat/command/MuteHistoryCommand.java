package wtf.kennn.vetrachat.command;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.moderation.MuteDuration;
import wtf.kennn.vetrachat.storage.MuteHistory;

public final class MuteHistoryCommand implements CommandExecutor, TabCompleter {
    private static final int SHOWN = 10;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MuteHistory history;
    private final Messages messages;

    public MuteHistoryCommand(MuteHistory history, Messages messages) {
        this.history = history;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!messages.allowed(sender, "vetrachat.moderate")) return true;
        if (args.length != 1) {
            messages.tell(sender, "usage-mutehistory");
            return true;
        }
        var target = KnownPlayers.find(args[0]);
        if (target == null) {
            messages.tell(sender, "unknown-player");
            return true;
        }
        Component name = Component.text(target.getName() == null ? args[0] : target.getName());
        List<MuteHistory.Entry> entries = history.of(target.getUniqueId());
        if (entries.isEmpty()) {
            messages.sendTemplate(sender, "messages.history-empty", "history-empty", Map.of("player", name));
            return true;
        }
        messages.sendTemplate(sender, "messages.history-title", "history-title", Map.of(
                "player", name, "total", Component.text(entries.size())));
        for (MuteHistory.Entry entry : entries.subList(0, Math.min(SHOWN, entries.size()))) {
            String key = entry.mute() ? "messages.history-mute" : "messages.history-unmute";
            messages.sendTemplate(sender, key, key, Map.of(
                    "date", Component.text(DATE.format(Instant.ofEpochMilli(entry.at()).atZone(ZoneId.systemDefault()))),
                    "staff", Component.text(entry.staff()),
                    "duration", Component.text(MuteDuration.format(entry.expires(), entry.at())),
                    "reason", Component.text(entry.reason())));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !sender.hasPermission("vetrachat.moderate")) return List.of();
        return CommandSuggestions.players(sender, args[0]);
    }
}
