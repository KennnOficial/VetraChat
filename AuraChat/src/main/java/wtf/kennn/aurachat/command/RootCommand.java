package wtf.kennn.aurachat.command;

import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import wtf.kennn.aurachat.message.Messages;

public final class RootCommand implements CommandExecutor, TabCompleter {
    private final Messages messages;
    private final HelpMenu help;
    private final Runnable reload;

    public RootCommand(Messages messages, HelpMenu help, Runnable reload) {
        this.messages = messages;
        this.help = help;
        this.reload = reload;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (messages.allowed(sender, "aurachat.admin")) {
                reload.run();
                messages.tell(sender, "reloaded");
            }
            return true;
        }
        help.show(sender);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        List<String> choices = sender.hasPermission("aurachat.admin")
                ? List.of("help", "reload") : List.of("help");
        return CommandSuggestions.matching(choices, args[0]);
    }
}
