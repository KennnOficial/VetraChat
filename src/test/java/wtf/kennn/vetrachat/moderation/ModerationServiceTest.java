package wtf.kennn.vetrachat.moderation;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ModerationServiceTest {
    private final PluginFixture fixture = new PluginFixture();
    private final PlayerState state = mock(PlayerState.class);
    private final Messages messages = mock(Messages.class);
    private final ModerationService moderation = new ModerationService(fixture.plugin, state, messages);
    private final Player player = fixture.player("Alice");

    @Test void mutedPlayerCannotBypassWithOperatorPermissions() {
        fixture.config.set("antispam.enabled", false);
        when(player.hasPermission("vetrachat.bypass.antispam")).thenReturn(true);
        when(state.isMuted(player.getUniqueId())).thenReturn(true);
        assertFalse(moderation.canSpeak(player, "Hello"));
        verify(messages).tell(player, "muted");
    }

    @Test void rejectedRepeatedAndCapsMessagesDoNotReplaceLastAcceptedMessage() {
        fixture.config.set("antispam.cooldown-seconds", 0);
        assertTrue(moderation.canSpeak(player, "Hello there"));
        assertFalse(moderation.canSpeak(player, "  HELLO   there  "));
        assertFalse(moderation.canSpeak(player, "ABCDEFGHIJK"));
        assertFalse(moderation.canSpeak(player, "hello there"));
        assertTrue(moderation.canSpeak(player, "Another message"));
        assertTrue(moderation.canSpeak(player, "hello there"));
    }

    @Test void disconnectClearsCooldownAndPreviousMessage() {
        fixture.config.set("antispam.cooldown-seconds", 3600);
        assertTrue(moderation.canSpeak(player, "Hello"));
        assertFalse(moderation.canSpeak(player, "Another message"));
        moderation.forget(player.getUniqueId());
        assertTrue(moderation.canSpeak(player, "Hello"));
    }
}
