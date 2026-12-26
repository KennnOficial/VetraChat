package wtf.kennn.vetrachat.chat;

import java.io.File;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DynamicChannelsTest {
    @TempDir Path directory;

    @Test void createdChannelRestrictsReceptionAndMembershipSurvivesReload() throws Exception {
        var fixture = new PluginFixture();
        var state = mock(PlayerState.class);
        var service = new ChannelService(fixture.plugin, state);
        var owner = fixture.player("Owner");
        var member = fixture.player("Member");
        service.create("builders", owner);
        assertTrue(service.available(owner, "builders"));
        assertFalse(service.available(member, "builders"));
        assertFalse(service.canReceive(owner, member, "builders"));
        service.membership("builders", member.getUniqueId().toString(), true);
        assertTrue(service.canReceive(owner, member, "builders"));
        service.membership("builders", member.getUniqueId().toString(), false);
        when(member.hasPermission("vetrachat.channel.builders")).thenReturn(true);
        assertFalse(service.available(member, "builders"));
        assertFalse(service.canReceive(owner, member, "builders"));
        File saved = directory.resolve("config.yml").toFile();
        fixture.config.save(saved);
        when(fixture.plugin.getConfig()).thenReturn(YamlConfiguration.loadConfiguration(saved));
        var restored = new ChannelService(fixture.plugin, state);
        assertTrue(restored.available(owner, "builders"));
        assertFalse(restored.available(member, "builders"));
        restored.inherit("builders", member.getUniqueId().toString());
        assertTrue(restored.available(member, "builders"));
        fixture.plugin.getConfig().set("channels.builders.enabled", false);
        assertFalse(restored.available(owner, "builders"));
        fixture.plugin.getConfig().set("channels.builders", null);
        assertFalse(restored.ids().contains("builders"));
        assertThrows(IllegalArgumentException.class, () -> restored.membership("builders", member.getUniqueId().toString(), true));
    }

    @Test void invalidOrDuplicateIdsCannotOverwriteConfiguration() {
        var fixture = new PluginFixture();
        var service = new ChannelService(fixture.plugin, mock(PlayerState.class));
        var owner = fixture.player("Owner");
        for (String id : new String[]{"global", "staff", "local", "UPPER", "bad.id", "", "two words"}) {
            assertThrows(IllegalArgumentException.class, () -> service.create(id, owner));
        }
        verify(fixture.plugin, never()).saveConfig();
    }

    @Test void distributedConfigurationActuallyContainsAllNewFeatures() {
        var config = new PluginFixture().config;
        assertTrue(config.contains("channels.staff.restricted"));
        assertTrue(config.contains("chat.name.hover.lines"));
        assertTrue(config.contains("mentions.sound.name"));
        assertTrue(config.contains("menus.admin-title"));
        assertFalse(config.getString("chat.format").contains("\u00c2"));
    }
}
