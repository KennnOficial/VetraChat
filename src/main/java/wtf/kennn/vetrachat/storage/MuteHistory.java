package wtf.kennn.vetrachat.storage;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class MuteHistory {
    /** expires is 0 for permanent mutes and for unmutes. */
    public record Entry(boolean mute, long at, String staff, long expires, String reason) {
    }

    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration saved = new YamlConfiguration();

    public MuteHistory(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "history.yml");
    }

    public void load() {
        saved = YamlConfiguration.loadConfiguration(file);
    }

    public void add(UUID playerId, Entry entry) {
        List<Map<?, ?>> entries = new ArrayList<>(saved.getMapList(playerId.toString()));
        entries.add(Map.of("mute", entry.mute(), "at", entry.at(), "staff", entry.staff(),
                "expires", entry.expires(), "reason", entry.reason()));
        int maximum = Math.max(1, plugin.getConfig().getInt("history.max-entries", 50));
        while (entries.size() > maximum) entries.removeFirst();
        saved.set(playerId.toString(), entries);
        try {
            saved.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save history.yml: " + exception.getMessage());
        }
    }

    /** Newest first. */
    public List<Entry> of(UUID playerId) {
        List<Entry> result = new ArrayList<>();
        for (Map<?, ?> entry : saved.getMapList(playerId.toString())) {
            result.addFirst(new Entry(Boolean.TRUE.equals(entry.get("mute")), number(entry.get("at")),
                    String.valueOf(entry.get("staff")), number(entry.get("expires")), String.valueOf(entry.get("reason"))));
        }
        return result;
    }

    private long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0;
    }
}
