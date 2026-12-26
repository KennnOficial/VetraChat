package wtf.kennn.vetrachat.chat;

import java.util.Set;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.mockito.Mockito.*;

class MentionServiceTest {
    @Test void onlyVisibleRecipientsHearOneSoundAndCanOptOut() {
        var fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var state = mock(PlayerState.class);
        var mentions = new MentionService(fixture.plugin, state);
        when(alice.hasPermission("vetrachat.mentions")).thenReturn(true);
        when(alice.canSee(bob)).thenReturn(true);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayerExact("Bob")).thenReturn(bob);
            mentions.notifyRecipients(alice, "@Bob @Bob", Set.of(bob));
            verify(bob, times(1)).playSound((org.bukkit.Location) any(), anyString(), anyFloat(), anyFloat());
            clearInvocations(bob);
            mentions.notifyRecipients(alice, "@Bob", Set.of());
            verify(bob, never()).playSound((org.bukkit.Location) any(), anyString(), anyFloat(), anyFloat());
            when(state.mentionsDisabled(bob.getUniqueId())).thenReturn(true);
            mentions.notifyRecipients(alice, "@Bob", Set.of(bob));
            verify(bob, never()).playSound((org.bukkit.Location) any(), anyString(), anyFloat(), anyFloat());
        }
    }
}
