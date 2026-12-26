package wtf.kennn.vetrachat.moderation;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class ModerationService {
    private final JavaPlugin plugin;
    private final PlayerState state;
    private final Messages messages;
    private final Map<UUID, Long> lastSentAt = new HashMap<>();
    private final Map<UUID, String> lastMessage = new HashMap<>();

    public ModerationService(JavaPlugin plugin, PlayerState state, Messages messages) {
        this.plugin = plugin;
        this.state = state;
        this.messages = messages;
    }

    public boolean canSpeak(Player player, String text) {
        UUID playerId = player.getUniqueId();
        if (state.isMuted(playerId)) {
            return reject(player, "muted");
        }
        boolean enabled = plugin.getConfig().getBoolean("antispam.enabled");
        if (!enabled || player.hasPermission("vetrachat.bypass.antispam")) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (isOnCooldown(playerId, now)) {
            return reject(player, "cooldown");
        }
        String normalized = normalize(text);
        if (isRepeated(playerId, normalized)) {
            return reject(player, "repeated");
        }
        if (hasTooManyCapitals(text)) {
            return reject(player, "caps");
        }
        lastSentAt.put(playerId, now);
        lastMessage.put(playerId, normalized);
        return true;
    }

    private boolean isOnCooldown(UUID playerId, long now) {
        long seconds = Math.max(0, plugin.getConfig().getLong("antispam.cooldown-seconds", 2));
        Long previous = lastSentAt.get(playerId);
        return previous != null && (now - previous) / 1000.0 < seconds;
    }

    private boolean isRepeated(UUID playerId, String text) {
        return plugin.getConfig().getBoolean("antispam.block-repeated")
                && text.equals(lastMessage.get(playerId));
    }

    private boolean hasTooManyCapitals(String text) {
        long letters = text.codePoints().filter(Character::isLetter).count();
        int minimum = plugin.getConfig().getInt("antispam.caps-min-letters", 10);
        if (letters == 0 || letters < minimum) {
            return false;
        }
        long capitals = text.codePoints().filter(Character::isUpperCase).count();
        double maximum = plugin.getConfig().getDouble("antispam.max-caps-percent", 70);
        return capitals * 100.0 / letters > maximum;
    }

    private String normalize(String text) {
        return text.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private boolean reject(Player player, String message) {
        messages.tell(player, message);
        return false;
    }

    public void forget(UUID playerId) {
        lastSentAt.remove(playerId);
        lastMessage.remove(playerId);
    }
}
