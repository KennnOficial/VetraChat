package wtf.kennn.vetrachat.language;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.game.GameType;

/** Moves texts written by versions before 0.3.0 from config.yml to the language files. */
public final class LegacyTexts {
    private static final List<String> SECTIONS = List.of("messages", "menus", "help");
    /** Defaults of past versions that were later reworded, so they do not count as edited by the owner. */
    private static final Set<String> RETIRED = Set.of("{prefix}&7Usage: &6/channel <global|local|staff>");
    private static final List<String> OLD_HOVER = List.of(
            "&6{player}", "&7World: &e{world}", "&7Click to send a private message.");

    private LegacyTexts() {
    }

    /** Texts the owner had edited are kept in the default language; untouched ones are now translated. */
    public static void migrate(JavaPlugin plugin, Languages languages) {
        var config = plugin.getConfig();
        boolean texts = SECTIONS.stream().anyMatch(config::isConfigurationSection);
        boolean games = List.of(GameType.values()).stream().anyMatch(type -> config.isList(type.path() + ".entries"));
        if (!texts && !games) return;
        if (!backUp(plugin)) return;

        String language = Languages.defaultCode(plugin);
        for (String name : SECTIONS) {
            var section = config.getConfigurationSection(name);
            if (section == null) continue;
            for (String key : section.getKeys(true)) {
                String path = name + "." + key;
                String value = config.getString(path);
                if (!config.isString(path) || value.equals(languages.builtIn("en", path)) || RETIRED.contains(value)) continue;
                boolean known = languages.builtIn("en", path) != null || path.startsWith("messages.channel-");
                if (known) languages.put(language, path, value);
            }
            config.set(name, null);
        }
        if (texts) languages.save(language);
        for (GameType type : GameType.values()) {
            String path = type.path() + ".entries";
            if (!config.isList(path)) continue;
            List<String> entries = config.getStringList(path);
            config.set(path, null);
            if (!entries.equals(config.getStringList(path + ".en"))) config.set(path + "." + language, entries);
        }
        if (config.getStringList("chat.name.hover.lines").equals(OLD_HOVER)) config.set("chat.name.hover.lines", List.of());
        plugin.saveConfig();
        plugin.getLogger().info("Texts moved from config.yml to the lang folder.");
    }

    private static boolean backUp(JavaPlugin plugin) {
        File original = new File(plugin.getDataFolder(), "config.yml");
        File copy = new File(plugin.getDataFolder(), "config-before-languages.yml");
        try {
            if (original.exists() && !copy.exists()) Files.copy(original.toPath(), copy.toPath());
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Texts were not moved because config.yml could not be backed up: " + exception.getMessage());
            return false;
        }
    }
}
