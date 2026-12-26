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
    private final StaffAlerts alerts = mock(StaffAlerts.class);
    private final ModerationService moderation = new ModerationService(fixture.plugin, state, messages, alerts);
    private final Player player = fixture.player("Alice");

    private boolean canSpeak(Player player, String text) {
        return moderation.review(player, text) != null;
    }

    @Test void mutedPlayerCannotBypassWithOperatorPermissions() {
        fixture.config.set("antispam.enabled", false);
        when(player.hasPermission("vetrachat.bypass.antispam")).thenReturn(true);
        when(state.isMuted(player.getUniqueId())).thenReturn(true);
        when(state.muteReason(player.getUniqueId())).thenReturn("Spam");
        assertFalse(canSpeak(player, "Hello"));
        verify(messages).tell(player, "muted");
    }

    @Test void rejectedRepeatedAndCapsMessagesDoNotReplaceLastAcceptedMessage() {
        fixture.config.set("antispam.cooldown-seconds", 0);
        assertTrue(canSpeak(player, "Hello there"));
        assertFalse(canSpeak(player, "  HELLO   there  "));
        assertFalse(canSpeak(player, "ABCDEFGHIJK"));
        assertFalse(canSpeak(player, "hello there"));
        assertTrue(canSpeak(player, "Another message"));
        assertTrue(canSpeak(player, "hello there"));
    }

    @Test void disconnectClearsCooldownAndPreviousMessage() {
        fixture.config.set("antispam.cooldown-seconds", 3600);
        assertTrue(canSpeak(player, "Hello"));
        assertFalse(canSpeak(player, "Another message"));
        moderation.forget(player.getUniqueId());
        assertTrue(canSpeak(player, "Hello"));
    }

    @Test void filteredMessageIsBlockedOrCensoredAndAlertsAreLimited() {
        fixture.config.set("antispam.enabled", false);
        fixture.config.set("filter.words", java.util.List.of("tonto"));
        assertNull(moderation.review(player, "eres TONTO"));
        assertNull(moderation.review(player, "t0nto"));
        verify(messages, times(2)).tell(player, "filtered-word");
        verify(alerts, times(1)).send(eq("alert-filter"), anyMap(), eq(player));
        fixture.config.set("filter.action", "censor");
        assertEquals("eres ***!", moderation.review(player, "eres tonto!"));
        assertFalse(moderation.passesFilter(player, "eres tonto!"));
    }

    @Test void colorCodesDoNotHideWordsAndBypassSkipsTheFilter() {
        fixture.config.set("antispam.enabled", false);
        fixture.config.set("filter.words", java.util.List.of("tonto"));
        when(player.hasPermission("vetrachat.color")).thenReturn(true);
        assertNull(moderation.review(player, "to&anto"));
        assertEquals("&aHola", moderation.review(player, "&aHola"));
        when(player.hasPermission("vetrachat.bypass.filter")).thenReturn(true);
        assertEquals("tonto", moderation.review(player, "tonto"));
    }

    @Test void filteredMessageDoesNotStartTheCooldown() {
        assertNull(moderation.review(player, "entra a play.example.net"));
        assertNotNull(moderation.review(player, "hola"));
    }
}
