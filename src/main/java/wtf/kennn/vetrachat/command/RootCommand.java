package wtf.kennn.vetrachat.command;

import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import wtf.kennn.vetrachat.message.Messages;

public final class RootCommand implements CommandExecutor, TabCompleter {
    private final Messages messages;
    private final HelpMenu help;
    private final Runnable reload;
    private java.util.function.Consumer<org.bukkit.entity.Player> adminMenu;

    public RootCommand(Messages messages, HelpMenu help, Runnable reload) {
        this.messages = messages;
        this.help = help;
        this.reload = reload;
    }

    public void adminMenu(java.util.function.Consumer<org.bukkit.entity.Player> menu) {
        this.adminMenu = menu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("admin")) {
            if (!messages.allowed(sender, "vetrachat.admin")) return true;
            if (sender instanceof org.bukkit.entity.Player player && adminMenu != null) adminMenu.accept(player);
            else messages.tell(sender, "players-only");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (messages.allowed(sender, "vetrachat.admin")) {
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
        List<String> choices = sender.hasPermission("vetrachat.admin")
                ? List.of("help", "admin", "reload") : List.of("help");
        return CommandSuggestions.matching(choices, args[0]);
    }
}
