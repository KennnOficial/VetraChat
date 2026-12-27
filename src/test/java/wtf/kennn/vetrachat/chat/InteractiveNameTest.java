package wtf.kennn.vetrachat.chat;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.PluginManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class InteractiveNameTest {
    @Test void onlyPlayerNameIsInteractiveAndUserTokensRemainLiteral() {
        var fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var world = mock(World.class);
        when(world.getName()).thenReturn("lobby");
        when(alice.getWorld()).thenReturn(world);
        fixture.config.set("chat.format", "{player} > {message}");
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getPluginManager).thenReturn(mock(PluginManager.class));
            var result = new ChatFormatter(fixture.plugin, new wtf.kennn.vetrachat.language.Languages(fixture.plugin)).format(alice, Component.text("Hi {player}"));
            assertEquals("Alice > Hi {player}", PlainTextComponentSerializer.plainText().serialize(result));
            assertTrue(hasClick(result));
            fixture.config.set("chat.name.click.enabled", false);
            fixture.config.set("chat.name.hover.enabled", false);
            var plain = new ChatFormatter(fixture.plugin, new wtf.kennn.vetrachat.language.Languages(fixture.plugin)).format(alice, Component.text("Hi"));
            assertFalse(hasClick(plain));
        }
    }

    private boolean hasClick(Component component) {
        return component.clickEvent() != null || component.children().stream().anyMatch(this::hasClick);
    }
}
