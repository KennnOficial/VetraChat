package wtf.kennn.vetrachat.storage;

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
    private final Map<UUID, Long> muteExpiry = new HashMap<>();
    private final Map<UUID, String> muteReasons = new HashMap<>();
    private final Set<UUID> privateDisabled = new HashSet<>();
    private final Set<UUID> mentionsDisabled = new HashSet<>();
    private final Set<UUID> socialSpies = new HashSet<>();
    private final Set<UUID> offlineMutes = new HashSet<>();
    private final Map<UUID, String> channels = new HashMap<>();
    private boolean chatLocked;

    public PlayerState(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        chatLocked = saved.getBoolean("locked");
        mutedPlayers.clear();
        muteExpiry.clear();
        muteReasons.clear();
        privateDisabled.clear();
        mentionsDisabled.clear();
        channels.clear();
        socialSpies.clear();
        offlineMutes.clear();
        for (String id : saved.getStringList("social-spies")) {
            UUID key = readId(id);
            if (key != null) socialSpies.add(key);
        }
        for (String id : saved.getStringList("offline-mutes")) {
            UUID key = readId(id);
            if (key != null) offlineMutes.add(key);
        }
        for (String id : saved.getStringList("private-disabled")) {
            UUID key = readId(id);
            if (key != null) privateDisabled.add(key);
        }
        for (String id : saved.getStringList("mentions-disabled")) {
            UUID key = readId(id);
            if (key != null) mentionsDisabled.add(key);
        }
        ConfigurationSection preferences = saved.getConfigurationSection("channels");
        if (preferences != null) for (String id : preferences.getKeys(false)) {
            UUID key = readId(id);
            if (key != null) channels.put(key, preferences.getString(id, "global"));
        }
        ConfigurationSection penalties = saved.getConfigurationSection("mute-details");
        if (penalties != null) for (String id : penalties.getKeys(false)) {
            UUID key = readId(id);
            if (key != null) {
                muteExpiry.put(key, penalties.getLong(id + ".expires"));
                muteReasons.put(key, penalties.getString(id + ".reason", "No reason provided."));
            }
        }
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
        saved.set("private-disabled", privateDisabled.stream().map(UUID::toString).toList());
        saved.set("mentions-disabled", mentionsDisabled.stream().map(UUID::toString).toList());
        saved.set("social-spies", socialSpies.stream().map(UUID::toString).toList());
        saved.set("offline-mutes", offlineMutes.stream().map(UUID::toString).toList());
        channels.forEach((id, channel) -> saved.set("channels." + id, channel));
        muteExpiry.forEach((id, expiry) -> {
            saved.set("mute-details." + id + ".expires", expiry);
            saved.set("mute-details." + id + ".reason", muteReason(id));
        });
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
        long expires = muteExpiry.getOrDefault(playerId, 0L);
        if (expires > 0 && expires <= System.currentTimeMillis()) {
            setMuted(playerId, false);
        }
        return mutedPlayers.contains(playerId);
    }

    public void muteUntil(UUID playerId, long expires, String reason) {
        mutedPlayers.add(playerId);
        muteExpiry.put(playerId, expires);
        muteReasons.put(playerId, reason);
        offlineMutes.remove(playerId);
    }

    public Set<UUID> expireMutes() {
        Set<UUID> expired = new HashSet<>();
        long now = System.currentTimeMillis();
        for (UUID playerId : new HashSet<>(muteExpiry.keySet())) {
            long expires = muteExpiry.getOrDefault(playerId, 0L);
            if (expires > 0 && expires <= now) {
                setMuted(playerId, false);
                expired.add(playerId);
            }
        }
        return expired;
    }

    public String muteReason(UUID playerId) {
        return muteReasons.getOrDefault(playerId, "No reason provided.");
    }

    public long muteExpires(UUID playerId) {
        return muteExpiry.getOrDefault(playerId, 0L);
    }

    public boolean privateDisabled(UUID playerId) { return privateDisabled.contains(playerId); }
    public boolean mentionsDisabled(UUID playerId) { return mentionsDisabled.contains(playerId); }
    public boolean socialSpy(UUID playerId) { return socialSpies.contains(playerId); }
    public boolean toggleSocialSpy(UUID playerId) { return toggle(socialSpies, playerId); }
    /** Marks a mute given while the player was offline, until takeOfflineMute checks it. */
    public void markOfflineMute(UUID playerId) { offlineMutes.add(playerId); }
    public boolean takeOfflineMute(UUID playerId) { return offlineMutes.remove(playerId); }
    public boolean togglePrivate(UUID playerId) { return toggle(privateDisabled, playerId); }
    public boolean toggleMentions(UUID playerId) { return toggle(mentionsDisabled, playerId); }
    public String channel(UUID playerId) { return channels.getOrDefault(playerId, "global"); }
    public void channel(UUID playerId, String channel) { channels.put(playerId, channel); }

    private boolean toggle(Set<UUID> entries, UUID playerId) {
        if (entries.remove(playerId)) return false;
        entries.add(playerId);
        return true;
    }

    public void setMuted(UUID playerId, boolean muted) {
        muteExpiry.remove(playerId);
        muteReasons.remove(playerId);
        offlineMutes.remove(playerId);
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
