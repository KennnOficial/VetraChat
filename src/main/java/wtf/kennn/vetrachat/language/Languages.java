package wtf.kennn.vetrachat.language;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** The texts of every language. Until load() is called, only the ones inside the plugin are available. */
public final class Languages {
    public static final List<String> CODES = List.of("es", "en", "pt");

    private final JavaPlugin plugin;
    private final Map<String, YamlConfiguration> bundled = new HashMap<>();
    private final Map<String, YamlConfiguration> texts = new HashMap<>();

    public Languages(JavaPlugin plugin) {
        this.plugin = plugin;
        for (String code : CODES) {
            var input = Objects.requireNonNull(Languages.class.getResourceAsStream("/lang/" + code + ".yml"));
            bundled.put(code, YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8)));
            texts.put(code, withDefaults(new YamlConfiguration(), code));
        }
    }

    private YamlConfiguration withDefaults(YamlConfiguration config, String code) {
        config.setDefaults(bundled.get(code));
        return config;
    }

    private File file(String code) {
        return new File(plugin.getDataFolder(), "lang/" + code + ".yml");
    }

    /** Reads the editable files, creating them and adding texts from newer versions as needed. */
    public void load() {
        for (String code : CODES) {
            File file = file(code);
            YamlConfiguration loaded = new YamlConfiguration();
            try {
                if (!file.exists()) {
                    file.getParentFile().mkdirs();
                    try (var input = Languages.class.getResourceAsStream("/lang/" + code + ".yml")) {
                        Files.copy(Objects.requireNonNull(input), file.toPath());
                    }
                }
                loaded.load(file);
            } catch (IOException | InvalidConfigurationException exception) {
                // The file is left untouched so a typo in it does not cost the owner their texts.
                plugin.getLogger().severe("Could not read lang/" + code + ".yml, using the built-in texts: " + exception.getMessage());
                texts.put(code, withDefaults(new YamlConfiguration(), code));
                continue;
            }
            boolean outdated = keys(code).stream().anyMatch(key -> !loaded.contains(key, true));
            texts.put(code, withDefaults(loaded, code));
            if (outdated) save(code);
        }
    }

    public void save(String code) {
        YamlConfiguration config = texts.get(code);
        config.options().copyDefaults(true);
        try {
            config.save(file(code));
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save lang/" + code + ".yml: " + exception.getMessage());
        }
    }

    public void put(String code, String path, String value) {
        texts.get(code).set(path, value);
    }

    /** Returns null if there is no such text. */
    public String text(String code, String path) {
        return texts.get(code).getString(path);
    }

    public String text(CommandSender viewer, String path) {
        return text(code(viewer), path);
    }

    public String builtIn(String code, String path) {
        return bundled.get(code).getString(path);
    }

    public List<String> keys(String code) {
        YamlConfiguration config = bundled.get(code);
        return config.getKeys(true).stream().filter(config::isString).toList();
    }

    public String code(CommandSender viewer) {
        if (viewer instanceof Player player && plugin.getConfig().getBoolean("language.use-client-language")) {
            Locale locale = player.locale();
            if (locale != null && CODES.contains(locale.getLanguage())) return locale.getLanguage();
        }
        return defaultCode(plugin);
    }

    /** The language of the console, chat games and players whose own language is not available. */
    public static String defaultCode(JavaPlugin plugin) {
        String code = plugin.getConfig().getString("language.default", "en").strip().toLowerCase(Locale.ROOT);
        return CODES.contains(code) ? code : "en";
    }
}
