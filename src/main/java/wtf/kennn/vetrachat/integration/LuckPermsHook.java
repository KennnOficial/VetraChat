package wtf.kennn.vetrachat.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class LuckPermsHook {
    private final JavaPlugin plugin;

    public LuckPermsHook(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public String prefix(Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            return "";
        }
        try {
            Class<?> provider = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object api = provider.getMethod("get").invoke(null);
            Class<?> luckApi = Class.forName("net.luckperms.api.LuckPerms");
            Object adapter = luckApi.getMethod("getPlayerAdapter", Class.class).invoke(api, Player.class);
            Class<?> adapterType = Class.forName("net.luckperms.api.platform.PlayerAdapter");
            Object meta = adapterType.getMethod("getMetaData", Object.class).invoke(adapter, player);
            String value = (String) Class.forName("net.luckperms.api.cacheddata.CachedMetaData").getMethod("getPrefix").invoke(meta);
            return value == null ? "" : value;
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().warning("Could not read the LuckPerms prefix: " + ex.getMessage());
            return "";
        }
    }
}
