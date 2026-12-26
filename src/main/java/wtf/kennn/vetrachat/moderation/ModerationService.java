package wtf.kennn.vetrachat.moderation;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class ModerationService {
    private static final long ALERT_INTERVAL = 5_000;
    private static final Pattern COLOR_CODE = Pattern.compile("(?i)&(?:#[0-9a-f]{6}|[0-9a-fk-or])");

    private final JavaPlugin plugin;
    private final PlayerState state;
    private final Messages messages;
    private final ContentFilter filter;
    private final StaffAlerts alerts;
    private final Map<UUID, Long> lastAlertAt = new HashMap<>();
    private final Map<UUID, Long> lastSentAt = new HashMap<>();
    private final Map<UUID, String> lastMessage = new HashMap<>();

    public ModerationService(JavaPlugin plugin, PlayerState state, Messages messages, StaffAlerts alerts) {
        this.plugin = plugin;
        this.state = state;
        this.messages = messages;
        this.alerts = alerts;
        this.filter = new ContentFilter(plugin);
    }

    /** Returns the text to send, possibly censored, or null if the message was rejected. */
    public String review(Player player, String text) {
        UUID playerId = player.getUniqueId();
        if (state.isMuted(playerId)) {
            explainMute(player);
            return null;
        }
        boolean enabled = plugin.getConfig().getBoolean("antispam.enabled");
        if (!enabled || player.hasPermission("vetrachat.bypass.antispam")) {
            return applyFilter(player, text);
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
        String accepted = applyFilter(player, text);
        if (accepted == null) return null;
        lastSentAt.put(playerId, now);
        lastMessage.put(playerId, normalized);
        return accepted;
    }

    public void explainMute(Player player) {
        UUID playerId = player.getUniqueId();
        messages.tell(player, "muted");
        messages.sendTemplate(player, "messages.muted-info", "muted-info", Map.of(
                "reason", Component.text(state.muteReason(playerId)),
                "remaining", Component.text(MuteDuration.format(state.muteExpires(playerId), System.currentTimeMillis()))));
    }

    /** For text that cannot be censored in place: any violation rejects it. */
    public boolean passesFilter(Player player, String text) {
        if (player.hasPermission("vetrachat.bypass.filter")) return true;
        var result = filter.inspect(text);
        if (result.violation() == null) return true;
        rejectFiltered(player, text, result.violation());
        return false;
    }

    private String applyFilter(Player player, String text) {
        if (player.hasPermission("vetrachat.bypass.filter")) return text;
        // Color codes in the middle of a word would hide it from the filter.
        String visible = player.hasPermission("vetrachat.color") ? COLOR_CODE.matcher(text).replaceAll("") : text;
        var result = filter.inspect(visible);
        if (result.violation() == null) return text;
        if (plugin.getConfig().getString("filter.action", "block").equalsIgnoreCase("censor")) {
            alert(player, text, result.violation());
            return result.censored();
        }
        rejectFiltered(player, text, result.violation());
        return null;
    }

    private void rejectFiltered(Player player, String text, ContentFilter.Violation violation) {
        messages.tell(player, violation == ContentFilter.Violation.WORD ? "filtered-word" : "filtered-advertising");
        alert(player, text, violation);
    }

    /** Rejected messages have no cooldown, so alerts need their own limit. */
    private void alert(Player player, String text, ContentFilter.Violation violation) {
        long now = System.currentTimeMillis();
        Long previous = lastAlertAt.get(player.getUniqueId());
        if (previous != null && now - previous < ALERT_INTERVAL) return;
        lastAlertAt.put(player.getUniqueId(), now);
        alerts.send("alert-filter", Map.of(
                "player", Component.text(player.getName()),
                "type", Component.text(violation.name().toLowerCase(Locale.ROOT)),
                "message", Component.text(text)), player);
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

    private String reject(Player player, String message) {
        messages.tell(player, message);
        return null;
    }

    public void forget(UUID playerId) {
        lastAlertAt.remove(playerId);
        lastSentAt.remove(playerId);
        lastMessage.remove(playerId);
    }
}
