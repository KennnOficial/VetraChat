package wtf.kennn.aurachat.storage;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class PlayerState {
    private final JavaPlugin plugin;
    private final File file;
    private final Set<UUID> mutedPlayers = new HashSet<>();
    private final Map<UUID, Set<UUID>> ignoredPlayers = new HashMap<>();
    private boolean chatLocked;

    public PlayerState(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        chatLocked = saved.getBoolean("locked");
        mutedPlayers.clear();
        ignoredPlayers.clear();
        for (String id : saved.getStringList("muted")) {
            UUID playerId = readId(id);
            if (playerId != null) {
                mutedPlayers.add(playerId);
            }
        }
        loadIgnoredPlayers(saved.getConfigurationSection("ignored"));
    }

    private void loadIgnoredPlayers(ConfigurationSection section) {
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            UUID playerId = readId(id);
            if (playerId == null) {
                continue;
            }
            Set<UUID> targets = new HashSet<>();
            for (String target : section.getStringList(id)) {
                UUID targetId = readId(target);
                if (targetId != null) {
                    targets.add(targetId);
                }
            }
            ignoredPlayers.put(playerId, targets);
        }
    }

    private UUID readId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Invalid player UUID in players.yml: " + value);
            return null;
        }
    }

    public void save() {
        YamlConfiguration saved = new YamlConfiguration();
        saved.set("locked", chatLocked);
        saved.set("muted", mutedPlayers.stream().map(UUID::toString).toList());
        for (var entry : ignoredPlayers.entrySet()) {
            saved.set("ignored." + entry.getKey(), entry.getValue().stream().map(UUID::toString).toList());
        }
        try {
            saved.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save players.yml: " + exception.getMessage());
        }
    }

    public boolean isLocked() {
        return chatLocked;
    }

    public void toggleLock() {
        chatLocked = !chatLocked;
    }

    public boolean isMuted(UUID playerId) {
        return mutedPlayers.contains(playerId);
    }

    public void setMuted(UUID playerId, boolean muted) {
        if (muted) {
            mutedPlayers.add(playerId);
        } else {
            mutedPlayers.remove(playerId);
        }
    }

    public boolean ignores(UUID viewer, UUID sender) {
        return ignoredPlayers.getOrDefault(viewer, Collections.emptySet()).contains(sender);
    }

    public boolean toggleIgnore(UUID viewer, UUID sender) {
        Set<UUID> targets = ignoredPlayers.computeIfAbsent(viewer, key -> new HashSet<>());
        if (targets.remove(sender)) {
            return false;
        }
        targets.add(sender);
        return true;
    }
}
