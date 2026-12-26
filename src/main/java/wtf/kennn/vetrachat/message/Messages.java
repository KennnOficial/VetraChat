package wtf.kennn.vetrachat.message;

import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class Messages {
    private final JavaPlugin plugin;
    private final LegacyComponentSerializer colors = LegacyComponentSerializer.legacyAmpersand();

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Component color(String text) {
        return colors.deserialize(text);
    }

    public Component configured(String path, String fallback) {
        String text = plugin.getConfig().getString(path, fallback);
        String prefix = plugin.getConfig().getString("appearance.prefix", "&8[&6&lVetraChat&8]&r ");
        return color(text.replace("{prefix}", prefix));
    }

    public void tell(CommandSender sender, String key) {
        sender.sendMessage(configured("messages." + key, key));
    }

    public void broadcast(String key) {
        plugin.getServer().broadcast(configured("messages." + key, key));
    }

    public void sendTemplate(CommandSender sender, String path, String fallback,
                             Map<String, Component> values) {
        Component text = configured(path, fallback);
        if (!values.isEmpty()) {
            String expression = values.keySet().stream()
                    .map(Pattern::quote)
                    .collect(Collectors.joining("|", "\\{(", ")}"));
            text = text.replaceText(builder -> builder
                    .match(Pattern.compile(expression))
                    .replacement((match, component) -> values.get(match.group(1))));
        }
        sender.sendMessage(text);
    }

    public boolean allowed(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        tell(sender, "no-permission");
        return false;
    }
}
