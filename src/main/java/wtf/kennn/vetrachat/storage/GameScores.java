package wtf.kennn.vetrachat.storage;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class GameScores {
    public record Score(String name, int wins) {
    }

    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration saved = new YamlConfiguration();

    public GameScores(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "games.yml");
    }

    public void load() {
        saved = YamlConfiguration.loadConfiguration(file);
    }

    public int addWin(UUID playerId, String name) {
        int wins = saved.getInt(playerId + ".wins") + 1;
        saved.set(playerId + ".name", name);
        saved.set(playerId + ".wins", wins);
        try {
            saved.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save games.yml: " + exception.getMessage());
        }
        return wins;
    }

    public List<Score> top(int limit) {
        return saved.getKeys(false).stream()
                .map(id -> new Score(saved.getString(id + ".name", id), saved.getInt(id + ".wins")))
                .sorted(Comparator.comparingInt(Score::wins).reversed().thenComparing(Score::name))
                .limit(limit).toList();
    }
}
