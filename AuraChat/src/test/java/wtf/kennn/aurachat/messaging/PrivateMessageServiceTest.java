package wtf.kennn.aurachat.messaging;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.Test;
import wtf.kennn.aurachat.PluginFixture;
import wtf.kennn.aurachat.message.Messages;
import wtf.kennn.aurachat.moderation.ModerationService;
import wtf.kennn.aurachat.storage.PlayerState;
import static org.mockito.Mockito.*;

class PrivateMessageServiceTest {
    @Test void deliveryEnablesReplyAndDisconnectRemovesBothDirections() {
        PluginFixture fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var state = mock(PlayerState.class);
        var messages = new Messages(fixture.plugin);
        var moderation = mock(ModerationService.class);
        when(moderation.canSpeak(any(), anyString())).thenReturn(true);
        var conversations = new PrivateMessageService(state, messages, moderation);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayerExact("Bob")).thenReturn(bob);
            bukkit.when(() -> Bukkit.getPlayer(alice.getUniqueId())).thenReturn(alice);
            bukkit.when(() -> Bukkit.getPlayer(bob.getUniqueId())).thenReturn(bob);
            conversations.sendTo(alice, "Bob", "Hello");
            conversations.reply(bob, "Hi");
            verify(alice, times(2)).sendMessage(any(Component.class));
            verify(bob, times(2)).sendMessage(any(Component.class));
            conversations.forget(alice.getUniqueId());
            clearInvocations(alice, bob, moderation);
            conversations.reply(bob, "Still there?");
            verify(bob).sendMessage(any(Component.class));
            verify(alice, never()).sendMessage(any(Component.class));
            verifyNoInteractions(moderation);
        }
    }

    @Test void ignorePreventsDeliveryBeforeAntispamAndReplyState() {
        PluginFixture fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var state = mock(PlayerState.class);
        when(state.ignores(bob.getUniqueId(), alice.getUniqueId())).thenReturn(true);
        var messages = mock(Messages.class);
        var moderation = mock(ModerationService.class);
        var conversations = new PrivateMessageService(state, messages, moderation);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayerExact("Bob")).thenReturn(bob);
            conversations.sendTo(alice, "Bob", "Hello");
            verify(messages).tell(alice, "unavailable");
            verifyNoInteractions(moderation);
            verify(bob, never()).sendMessage(any(Component.class));
            conversations.reply(alice, "Again");
            verify(messages).tell(alice, "no-reply");
        }
    }
}
