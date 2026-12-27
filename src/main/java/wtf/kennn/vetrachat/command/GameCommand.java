package wtf.kennn.vetrachat.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import wtf.kennn.vetrachat.game.GameService;
import wtf.kennn.vetrachat.game.GameType;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.GameScores;

public final class GameCommand implements CommandExecutor, TabCompleter {
    private final GameService games;
    private final GameScores scores;
    private final Messages messages;
    private final Consumer<Player> menu;

    public GameCommand(GameService games, GameScores scores, Messages messages, Consumer<Player> menu) {
        this.games = games;
        this.scores = scores;
        this.messages = messages;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String action = args.length == 0 ? "top" : args[0].toLowerCase(Locale.ROOT);
        if (action.equals("top")) {
            top(sender);
            return true;
        }
        if (!messages.allowed(sender, "vetrachat.admin")) return true;
        switch (action) {
            case "start" -> start(sender, args);
            case "stop" -> {
                if (!games.stop(System.currentTimeMillis())) messages.tell(sender, "game-none");
            }
            case "menu" -> {
                if (sender instanceof Player player) menu.accept(player);
                else messages.tell(sender, "players-only");
            }
            default -> messages.tell(sender, "usage-chatgames");
        }
        return true;
    }

    private void start(CommandSender sender, String[] args) {
        GameType type = args.length < 2 ? null : GameType.find(args[1]).orElse(null);
        if (args.length > 1 && type == null) messages.tell(sender, "usage-chatgames");
        else if (games.running()) messages.tell(sender, "game-running");
        else if (!games.start(type, System.currentTimeMillis())) messages.tell(sender, "game-unavailable");
    }

    private void top(CommandSender sender) {
        List<GameScores.Score> best = scores.top(10);
        if (best.isEmpty()) {
            messages.tell(sender, "game-top-empty");
            return;
        }
        messages.tell(sender, "game-top-title");
        for (int index = 0; index < best.size(); index++) {
            messages.sendTemplate(sender, "messages.game-top-entry", Map.of(
                    "position", Component.text(index + 1),
                    "player", Component.text(best.get(index).name()),
                    "wins", Component.text(best.get(index).wins())));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = sender.hasPermission("vetrachat.admin");
        if (args.length == 1) {
            return CommandSuggestions.matching(admin ? List.of("top", "start", "stop", "menu") : List.of("top"), args[0]);
        }
        return admin && args.length == 2 && args[0].equalsIgnoreCase("start")
                ? CommandSuggestions.matching(GameType.ids(), args[1]) : List.of();
    }
}
