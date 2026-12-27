package wtf.kennn.vetrachat.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.GameScores;
import wtf.kennn.vetrachat.storage.PlayerState;

/** Runs one chat game at a time. Every method must be called from the main thread. */
public final class GameService {
    private final JavaPlugin plugin;
    private final PlayerState state;
    private final Messages messages;
    private final GameScores scores;
    private final RoundFactory rounds;
    private final Random random;
    private RoundFactory.Round active;
    private String previousPrompt;
    private long startedAt;
    private long endsAt;
    private long lastEndedAt;

    public GameService(JavaPlugin plugin, PlayerState state, Messages messages, GameScores scores, Random random) {
        this.plugin = plugin;
        this.state = state;
        this.messages = messages;
        this.scores = scores;
        this.random = random;
        this.rounds = new RoundFactory(plugin, random);
        this.lastEndedAt = System.currentTimeMillis();
    }

    public boolean running() {
        return active != null;
    }

    public boolean enabled() {
        return plugin.getConfig().getBoolean("games.enabled");
    }

    public int entryCount(GameType type) {
        return rounds.entries(type).size();
    }

    /** Called every second. */
    public void tick(long now) {
        if (active != null) {
            if (!enabled()) finish(now);
            else if (now >= endsAt) timeOut(now);
            return;
        }
        var config = plugin.getConfig();
        long interval = Math.max(10, config.getLong("games.interval-seconds", 600)) * 1000;
        if (!enabled() || !config.getBoolean("games.automatic") || now - lastEndedAt < interval || state.isLocked()) return;
        if (plugin.getServer().getOnlinePlayers().size() < Math.max(1, config.getInt("games.min-players", 2))) return;
        // Without a playable game, wait a whole interval before looking again.
        if (!start(null, now)) lastEndedAt = now;
    }

    /** Starts the given game, or a random enabled one if type is null. Returns false if none can be played. */
    public boolean start(GameType type, long now) {
        if (active != null || !enabled()) return false;
        List<GameType> choices = new ArrayList<>(type == null ? List.of(GameType.values()) : List.of(type));
        if (type == null) choices.removeIf(choice -> !plugin.getConfig().getBoolean(choice.path() + ".enabled"));
        Collections.shuffle(choices, random);
        for (GameType choice : choices) {
            RoundFactory.Round round = rounds.create(choice, previousPrompt);
            if (round != null) {
                begin(round, now);
                return true;
            }
        }
        return false;
    }

    private void begin(RoundFactory.Round round, long now) {
        long seconds = Math.max(5, plugin.getConfig().getLong("games.duration-seconds", 45));
        active = round;
        previousPrompt = round.prompt();
        startedAt = now;
        endsAt = now + seconds * 1000;
        messages.broadcast("game-" + round.type().id(), Map.of(
                "prompt", Component.text(round.prompt()),
                "seconds", Component.text(seconds)));
        for (Player player : plugin.getServer().getOnlinePlayers()) messages.sound(player, "games.sounds.start");
    }

    /** Returns true if the text wins the current game; the caller then hides that message. */
    public boolean answer(Player player, String text, long now) {
        if (active == null || now >= endsAt || !enabled() || !player.hasPermission("vetrachat.games.play") || !active.accepts(text)) {
            return false;
        }
        RoundFactory.Round won = active;
        long elapsed = now - startedAt;
        finish(now);
        int wins = scores.addWin(player.getUniqueId(), player.getName());
        messages.broadcast("game-win", Map.of(
                "player", Component.text(player.getName()),
                "answer", Component.text(won.answers().getFirst()),
                "time", Component.text(String.format(Locale.ROOT, "%.1f", elapsed / 1000.0)),
                "wins", Component.text(wins)));
        messages.sound(player, "games.sounds.win");
        reward(player.getName(), won.type());
        return true;
    }

    private void reward(String playerName, GameType type) {
        List<String> commands = plugin.getConfig().getStringList(type.path() + ".rewards");
        if (commands.isEmpty()) commands = plugin.getConfig().getStringList("games.rewards");
        for (String command : commands) {
            if (command.isBlank()) continue;
            String line = command.strip().replaceFirst("^/", "").replace("{player}", playerName);
            // Run apart from the chat event, so a failing command cannot affect it or the other rewards.
            plugin.getServer().getScheduler().runTask(plugin, () ->
                    plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), line));
        }
    }

    private void timeOut(long now) {
        String answer = active.answers().getFirst();
        finish(now);
        boolean show = plugin.getConfig().getBoolean("games.show-answer", true);
        messages.broadcast(show ? "game-timeout" : "game-timeout-hidden", Map.of("answer", Component.text(answer)));
    }

    public boolean stop(long now) {
        if (active == null) return false;
        finish(now);
        messages.broadcast("game-stopped", Map.of());
        return true;
    }

    private void finish(long now) {
        active = null;
        lastEndedAt = now;
    }
}
