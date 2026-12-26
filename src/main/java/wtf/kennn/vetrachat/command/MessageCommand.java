package wtf.kennn.vetrachat.command;

import java.util.Arrays;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.messaging.PrivateMessageService;

public final class MessageCommand implements CommandExecutor, TabCompleter {
    private final PrivateMessageService conversations;
    private final Messages messages;
    private final boolean reply;

    public MessageCommand(PrivateMessageService conversations, Messages messages, boolean reply) {
        this.conversations = conversations;
        this.messages = messages;
        this.reply = reply;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.tell(sender, "players-only");
            return true;
        }
        if (!messages.allowed(sender, "vetrachat.msg")) {
            return true;
        }
        if (reply) {
            conversations.reply(player, String.join(" ", args));
        } else if (args.length < 2) {
            messages.tell(sender, "usage-msg");
        } else {
            String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            conversations.sendTo(player, args[0], text);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (reply || args.length != 1 || !sender.hasPermission("vetrachat.msg")) {
            return List.of();
        }
        return CommandSuggestions.players(sender, args[0]);
    }
}
