package wtf.kennn.vetrachat;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import static org.mockito.Mockito.*;

public final class PluginFixture {
    public final JavaPlugin plugin = mock(JavaPlugin.class);
    public final YamlConfiguration config;

    public PluginFixture() {
        var input = Objects.requireNonNull(getClass().getResourceAsStream("/config.yml"));
        config = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));
        config.set("language.default", "en");
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("VetraChatTest"));
    }

    public Player player(String name) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn(name);
        when(player.canSee(any(Player.class))).thenReturn(true);
        when(player.getPlayer()).thenReturn(player);
        return player;
    }
}
