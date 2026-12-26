package wtf.kennn.vetrachat.command;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class PublicChatCommand implements CommandExecutor, TabCompleter {
    private final PlayerState state;
    private final Messages messages;

    public PublicChatCommand(PlayerState state, Messages messages) {
        this.state = state;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!messages.allowed(sender, "vetrachat.admin")) {
            return true;
        }
        if (args.length != 1) {
            messages.tell(sender, "usage-chat");
            return true;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "lock" -> toggleLock();
            case "clear" -> clearChat();
            default -> messages.tell(sender, "usage-chat");
        }
        return true;
    }

    private void toggleLock() {
        state.toggleLock();
        state.save();
        messages.broadcast(state.isLocked() ? "chat-locked" : "chat-unlocked");
    }

    private void clearChat() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            for (int line = 0; line < 100; line++) {
                player.sendMessage(Component.empty());
            }
        }
        messages.broadcast("chat-cleared");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !sender.hasPermission("vetrachat.admin")) {
            return List.of();
        }
        return CommandSuggestions.matching(List.of("lock", "clear"), args[0]);
    }
}
