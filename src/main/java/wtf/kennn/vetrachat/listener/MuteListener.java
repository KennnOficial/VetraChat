package wtf.kennn.vetrachat.listener;

import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.moderation.ModerationService;
import wtf.kennn.vetrachat.moderation.StaffAlerts;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class MuteListener implements Listener {
    private final JavaPlugin plugin;
    private final PlayerState state;
    private final ModerationService moderation;
    private final StaffAlerts alerts;

    public MuteListener(JavaPlugin plugin, PlayerState state, ModerationService moderation, StaffAlerts alerts) {
        this.plugin = plugin;
        this.state = state;
        this.moderation = moderation;
        this.alerts = alerts;
    }

    /** Covers commands that talk to players without going through the chat event, such as /me. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String[] parts = event.getMessage().substring(1).strip().split("\\s+", 2);
        String label = parts[0].toLowerCase(Locale.ROOT);
        String name = label.substring(label.lastIndexOf(':') + 1);
        if (plugin.getConfig().getStringList("moderation.chat-commands").stream().noneMatch(name::equalsIgnoreCase)) return;
        Player player = event.getPlayer();
        if (state.isMuted(player.getUniqueId())) {
            moderation.explainMute(player);
            event.setCancelled(true);
        } else if (parts.length > 1 && !handledHere(label) && !moderation.passesFilter(player, parts[1])) {
            event.setCancelled(true);
        }
    }

    private boolean handledHere(String label) {
        var command = plugin.getServer().getPluginCommand(label);
        return command != null && command.getPlugin() == plugin;
    }

    /** Permissions cannot be read while a player is offline, so exemptions are checked when they return. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!state.takeOfflineMute(player.getUniqueId())) return;
        boolean exempt = player.hasPermission("vetrachat.mute.exempt");
        if (exempt) state.setMuted(player.getUniqueId(), false);
        state.save();
        if (exempt) alerts.send("alert-exempt", Map.of("player", Component.text(player.getName())), null);
    }
}
