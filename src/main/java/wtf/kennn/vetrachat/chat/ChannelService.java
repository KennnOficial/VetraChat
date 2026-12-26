package wtf.kennn.vetrachat.chat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.audience.Audience;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class ChannelService {
    private final JavaPlugin plugin;
    private final PlayerState state;

    public ChannelService(JavaPlugin plugin, PlayerState state) {
        this.plugin = plugin;
        this.state = state;
    }

    public List<String> ids() {
        Set<String> ids = new LinkedHashSet<>(List.of("global", "local", "staff"));
        var section = plugin.getConfig().getConfigurationSection("channels");
        if (section != null) ids.addAll(section.getKeys(false));
        return new ArrayList<>(ids);
    }

    public String name(String id) {
        return plugin.getConfig().getString("channels." + id + ".display-name", id);
    }

    public String scope(String id) {
        return plugin.getConfig().getString("channels." + id + ".scope", id.equals("local") ? "local" : "global");
    }

    public boolean restricted(String id) {
        return plugin.getConfig().getBoolean("channels." + id + ".restricted", !id.equals("global") && !id.equals("local"));
    }

    public boolean enabled(String id) {
        return ids().contains(id) && plugin.getConfig().getBoolean("channels." + id + ".enabled", true);
    }

    public boolean access(Player player, String id) {
        String path = "channels." + id;
        String uuid = player.getUniqueId().toString();
        if (plugin.getConfig().getStringList(path + ".blocked").contains(uuid)) return false;
        if (plugin.getConfig().getStringList(path + ".members").contains(uuid)) return true;
        String permission = plugin.getConfig().getString(path + ".permission", "vetrachat.channel." + id);
        return permission.isBlank() || player.hasPermission(permission);
    }

    public boolean available(Player player, String id) {
        return id != null && enabled(id) && access(player, id);
    }

    public void membership(String id, String uuid, boolean grant) {
        if (!ids().contains(id)) throw new IllegalArgumentException("Channel no longer exists.");
        var config = plugin.getConfig();
        String path = "channels." + id;
        var members = new ArrayList<>(config.getStringList(path + ".members"));
        var blocked = new ArrayList<>(config.getStringList(path + ".blocked"));
        members.remove(uuid);
        blocked.remove(uuid);
        (grant ? members : blocked).add(uuid);
        config.set(path + ".members", members);
        config.set(path + ".blocked", blocked);
        plugin.saveConfig();
    }

    public void inherit(String id, String uuid) {
        if (!ids().contains(id)) throw new IllegalArgumentException("Channel no longer exists.");
        for (String key : List.of("members", "blocked")) {
            var entries = new ArrayList<>(plugin.getConfig().getStringList("channels." + id + "." + key));
            entries.remove(uuid);
            plugin.getConfig().set("channels." + id + "." + key, entries);
        }
        plugin.saveConfig();
    }

    public void create(String id, Player creator) {
        if (!id.matches("[a-z][a-z0-9_-]{0,23}") || ids().contains(id)) {
            throw new IllegalArgumentException("Use a unique ID: lowercase letters, numbers, _ or - (max 24).");
        }
        String path = "channels." + id;
        var config = plugin.getConfig();
        config.set(path + ".display-name", id);
        config.set(path + ".enabled", true);
        config.set(path + ".scope", "global");
        config.set(path + ".restricted", true);
        config.set(path + ".permission", "vetrachat.channel." + id);
        config.set(path + ".format", "&6[" + id + "] &f{player} &8» &r{message}");
        config.set(path + ".radius", 100);
        config.set(path + ".members", List.of(creator.getUniqueId().toString()));
        plugin.saveConfig();
    }

    public boolean canReceive(Player sender, Audience viewer, String channel) {
        if (viewer instanceof Player recipient) {
            if (state.ignores(recipient.getUniqueId(), sender.getUniqueId())) return false;
            if (restricted(channel) && !access(recipient, channel)) return false;
            if (scope(channel).equals("local")) {
                if (!sender.getWorld().equals(recipient.getWorld())) return false;
                double radius = Math.max(0, plugin.getConfig().getDouble("channels." + channel + ".radius", 100));
                return sender.getLocation().distanceSquared(recipient.getLocation()) <= radius * radius;
            }
            return true;
        }
        return !restricted(channel) || viewer instanceof ConsoleCommandSender;
    }
}
