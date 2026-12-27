package wtf.kennn.vetrachat.chat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import java.util.regex.Pattern;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.integration.LuckPermsHook;
import wtf.kennn.vetrachat.integration.PlaceholderHook;
import wtf.kennn.vetrachat.language.Languages;

public final class ChatFormatter {
    private final JavaPlugin plugin;
    private final LuckPermsHook ranks;
    private final PlaceholderHook placeholders;
    private final Languages languages;
    private final LegacyComponentSerializer colors = LegacyComponentSerializer.legacyAmpersand();

    public ChatFormatter(JavaPlugin plugin, Languages languages) {
        this.languages = languages;
        this.plugin = plugin;
        this.ranks = new LuckPermsHook(plugin);
        this.placeholders = new PlaceholderHook(plugin);
    }

    public Component format(Player player, Component original) {
        return format(player, original, "global", null);
    }

    public Component format(Player player, Component original, String channel, MentionService mentions) {
        String template = channel.equals("global")
                ? plugin.getConfig().getString("chat.format", "{prefix}&f{player} &6» &r{message}")
                : plugin.getConfig().getString("channels." + channel + ".format", "&6[" + channel + "] &f{player} &8» &r{message}");
        template = placeholders.expand(player, template)
                .replace("{prefix}", ranks.prefix(player))
                .replace("{world}", player.getWorld().getName());
        Component body = messageBody(player, original);
        if (mentions != null) body = mentions.highlight(player, body);
        Component finalBody = body;
        Component name = playerName(player);
        return colors.deserialize(template).replaceText(builder -> builder
                .match(Pattern.compile("\\{(player|message)}"))
                .replacement((match, component) -> match.group(1).equals("player") ? name : finalBody));
    }

    private Component playerName(Player player) {
        Component name = Component.text(player.getName());
        if (plugin.getConfig().getBoolean("chat.name.hover.enabled", true)) {
            String hover = String.join("\n", plugin.getConfig().getStringList("chat.name.hover.lines"));
            // One rendered name is shared by every viewer, so it uses the default language.
            if (hover.isBlank()) hover = languages.text(Languages.defaultCode(plugin), "chat.hover").replace("|", "\n");
            hover = placeholders.expand(player, hover.replace("{player}", player.getName())
                    .replace("{world}", player.getWorld().getName()).replace("{prefix}", ranks.prefix(player)));
            name = name.hoverEvent(HoverEvent.showText(colors.deserialize(hover)));
        }
        if (plugin.getConfig().getBoolean("chat.name.click.enabled", true)) {
            String command = plugin.getConfig().getString("chat.name.click.command", "/msg {player} ");
            name = name.clickEvent(ClickEvent.suggestCommand(command.replace("{player}", player.getName())));
        }
        return name;
    }

    private Component messageBody(Player player, Component original) {
        if (!player.hasPermission("vetrachat.color")) {
            return original;
        }
        String text = PlainTextComponentSerializer.plainText().serialize(original);
        return colors.deserialize(text);
    }

}
