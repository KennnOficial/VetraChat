package wtf.kennn.vetrachat.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class PlaceholderHook {
    private final JavaPlugin plugin;

    public PlaceholderHook(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public String expand(Player player, String format) {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return format;
        }
        try {
            Class<?> api = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            return (String) api.getMethod("setPlaceholders", org.bukkit.OfflinePlayer.class, String.class).invoke(null, player, format);
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().warning("Could not expand PlaceholderAPI placeholders: " + ex.getMessage());
            return format;
        }
    }
}
