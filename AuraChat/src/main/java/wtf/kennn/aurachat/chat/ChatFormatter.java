package wtf.kennn.aurachat.chat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.aurachat.integration.LuckPermsHook;
import wtf.kennn.aurachat.integration.PlaceholderHook;

public final class ChatFormatter {
    private final JavaPlugin plugin;
    private final LuckPermsHook ranks;
    private final PlaceholderHook placeholders;
    private final LegacyComponentSerializer colors = LegacyComponentSerializer.legacyAmpersand();

    public ChatFormatter(JavaPlugin plugin) {
        this.plugin = plugin;
        this.ranks = new LuckPermsHook(plugin);
        this.placeholders = new PlaceholderHook(plugin);
    }

    public Component format(Player player, Component original) {
        String template = plugin.getConfig().getString("chat.format", "{prefix}&f{player} &6» &r{message}");
        template = placeholders.expand(player, template)
                .replace("{prefix}", ranks.prefix(player))
                .replace("{player}", player.getName())
                .replace("{world}", player.getWorld().getName());
        return insertMessage(template, messageBody(player, original));
    }

    private Component messageBody(Player player, Component original) {
        if (!player.hasPermission("aurachat.color")) {
            return original;
        }
        String text = PlainTextComponentSerializer.plainText().serialize(original);
        return colors.deserialize(text);
    }

    private Component insertMessage(String template, Component body) {
        String[] parts = template.split("\\{message}", -1);
        Component result = Component.empty();
        for (int index = 0; index < parts.length; index++) {
            if (index > 0) {
                result = result.append(body);
            }
            result = result.append(colors.deserialize(parts[index]));
        }
        return result;
    }
}
