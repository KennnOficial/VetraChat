package wtf.kennn.vetrachat.moderation;

import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.message.Messages;

public final class StaffAlerts {
    private final JavaPlugin plugin;
    private final Messages messages;

    public StaffAlerts(JavaPlugin plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    /** Tells online staff and the console, except whoever caused the alert (may be null). */
    public void send(String key, Map<String, Component> values, CommandSender except) {
        if (!plugin.getConfig().getBoolean("alerts.enabled", true)) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!player.equals(except) && player.hasPermission("vetrachat.alerts")) {
                messages.sendTemplate(player, "messages." + key, key, values);
            }
        }
        CommandSender console = plugin.getServer().getConsoleSender();
        if (!console.equals(except)) messages.sendTemplate(console, "messages." + key, key, values);
    }
}
