package wtf.kennn.vetrachat.chat;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.storage.PlayerState;

public final class MentionService {
    private static final Pattern MENTION = Pattern.compile("(?<![A-Za-z0-9_])@([A-Za-z0-9_]{1,16})(?![A-Za-z0-9_])");
    private final JavaPlugin plugin;
    private final PlayerState state;

    public MentionService(JavaPlugin plugin, PlayerState state) {
        this.plugin = plugin;
        this.state = state;
    }

    public boolean enabled(Player sender) {
        return plugin.getConfig().getBoolean("mentions.enabled", true) && sender.hasPermission("vetrachat.mentions");
    }

    public Component highlight(Player sender, Component body) {
        if (!enabled(sender)) return body;
        return body.replaceText(builder -> builder.match(MENTION).replacement((match, original) -> {
            Player target = Bukkit.getPlayerExact(match.group(1));
            if (target == null || !sender.canSee(target)) return original.build();
            String style = plugin.getConfig().getString("mentions.highlight", "&6");
            return LegacyComponentSerializer.legacyAmpersand().deserialize(style + match.group());
        }));
    }

    public void notifyRecipients(Player sender, String text, Set<Audience> recipients) {
        if (!enabled(sender)) return;
        Set<java.util.UUID> notified = new HashSet<>();
        var matcher = MENTION.matcher(text);
        while (matcher.find()) {
            Player target = Bukkit.getPlayerExact(matcher.group(1));
            if (target == null || target.equals(sender) || !sender.canSee(target) || !recipients.contains(target)) continue;
            if (state.mentionsDisabled(target.getUniqueId()) || !notified.add(target.getUniqueId())) continue;
            if (!plugin.getConfig().getBoolean("mentions.sound.enabled", true)) continue;
            String sound = plugin.getConfig().getString("mentions.sound.name", "minecraft:entity.experience_orb.pickup");
            float volume = (float) Math.max(0, plugin.getConfig().getDouble("mentions.sound.volume", 0.7));
            float pitch = (float) Math.max(0.5, plugin.getConfig().getDouble("mentions.sound.pitch", 1.2));
            target.playSound(target.getLocation(), sound, volume, pitch);
        }
    }
}
