package wtf.kennn.vetrachat.message;

import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.language.Languages;
import wtf.kennn.vetrachat.moderation.MuteDuration;

public final class Messages {
    private static final String LOCALIZED = "vetrachat.";
    /** Saved as the reason by versions before 0.3.0 when none was given. */
    private static final String OLD_NO_REASON = "No reason provided.";

    private final JavaPlugin plugin;
    private final Languages languages;
    private final LegacyComponentSerializer colors = LegacyComponentSerializer.legacyAmpersand();

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        this.languages = new Languages(plugin);
    }

    public Languages languages() {
        return languages;
    }

    public Component color(String text) {
        return colors.deserialize(text);
    }

    /** The text in the viewer's language, or the path itself if it does not exist. */
    public String text(CommandSender viewer, String path) {
        String text = languages.text(viewer, path);
        return text == null ? path : text;
    }

    public Component configured(CommandSender viewer, String path) {
        String prefix = plugin.getConfig().getString("appearance.prefix", "&8[&6&lVetraChat&8]&r ");
        return color(text(viewer, path).replace("{prefix}", prefix));
    }

    /** A template value that each viewer reads in their own language, taken from messages.<key>. */
    public static Component localized(String key) {
        return Component.translatable(LOCALIZED + key);
    }

    public static Component duration(long expires, long from) {
        return expires <= 0 ? localized("permanent") : Component.text(MuteDuration.format(expires, from));
    }

    public static Component reason(String reason) {
        return reason == null || reason.isBlank() || reason.equals(OLD_NO_REASON) ? localized("no-reason") : Component.text(reason);
    }

    public void tell(CommandSender sender, String key) {
        sender.sendMessage(configured(sender, "messages." + key));
    }

    public void broadcast(String key) {
        broadcast(key, Map.of());
    }

    public void broadcast(String key, Map<String, Component> values) {
        for (Player player : plugin.getServer().getOnlinePlayers()) sendTemplate(player, "messages." + key, values);
        sendTemplate(plugin.getServer().getConsoleSender(), "messages." + key, values);
    }

    public void sendTemplate(CommandSender sender, String path, Map<String, Component> values) {
        Component text = configured(sender, path);
        if (!values.isEmpty()) {
            String expression = values.keySet().stream()
                    .map(Pattern::quote)
                    .collect(Collectors.joining("|", "\\{(", ")}"));
            text = text.replaceText(builder -> builder
                    .match(Pattern.compile(expression))
                    .replacement((match, component) -> resolve(sender, values.get(match.group(1)))));
        }
        sender.sendMessage(text);
    }

    private Component resolve(CommandSender viewer, Component value) {
        return value instanceof TranslatableComponent translatable && translatable.key().startsWith(LOCALIZED)
                ? configured(viewer, "messages." + translatable.key().substring(LOCALIZED.length())) : value;
    }

    /** Plays the sound configured under path: enabled, name, volume and pitch. */
    public void sound(Player player, String path) {
        var config = plugin.getConfig();
        String name = config.getString(path + ".name", "");
        if (!config.getBoolean(path + ".enabled") || name.isBlank()) return;
        float volume = (float) Math.max(0, config.getDouble(path + ".volume", 0.7));
        float pitch = (float) Math.max(0.5, config.getDouble(path + ".pitch", 1.2));
        player.playSound(player.getLocation(), name, volume, pitch);
    }

    /** True if the viewer's language has this message. */
    public boolean has(CommandSender viewer, String key) {
        return languages.text(viewer, "messages." + key) != null;
    }

    public boolean allowed(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        tell(sender, "no-permission");
        return false;
    }
}
