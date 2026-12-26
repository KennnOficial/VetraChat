package wtf.kennn.vetrachat.messaging;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.moderation.ModerationService;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.mockito.Mockito.*;

class PrivateMessageServiceTest {
    @Test void deliveryEnablesReplyAndDisconnectRemovesBothDirections() {
        PluginFixture fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var state = mock(PlayerState.class);
        var messages = new Messages(fixture.plugin);
        var moderation = mock(ModerationService.class);
        when(moderation.review(any(), anyString())).thenAnswer(call -> call.getArgument(1));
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
    @Test void privateToggleBlocksBothDirectionsAndReply() {
        PluginFixture fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var state = mock(PlayerState.class);
        var messages = mock(Messages.class);
        var moderation = mock(ModerationService.class);
        when(moderation.review(any(), anyString())).thenAnswer(call -> call.getArgument(1));
        var conversations = new PrivateMessageService(state, messages, moderation);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayerExact("Bob")).thenReturn(bob);
            bukkit.when(() -> Bukkit.getPlayer(alice.getUniqueId())).thenReturn(alice);
            conversations.sendTo(alice, "Bob", "First");
            when(state.privateDisabled(bob.getUniqueId())).thenReturn(true);
            conversations.reply(bob, "Reply");
            verify(messages).tell(bob, "private-unavailable");
            conversations.sendTo(alice, "Bob", "Second");
            verify(messages).tell(alice, "private-unavailable");
        }
    }

    @Test void vanishedRecipientLooksOffline() {
        var fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        when(alice.canSee(bob)).thenReturn(false);
        var messages = mock(Messages.class);
        var conversations = new PrivateMessageService(mock(PlayerState.class), messages, mock(ModerationService.class));
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayerExact("Bob")).thenReturn(bob);
            conversations.sendTo(alice, "Bob", "Hello");
            verify(messages).tell(alice, "not-online");
            verify(bob, never()).sendMessage(any(Component.class));
        }
    }

    @Test void socialSpyNeedsBothTheToggleAndThePermission() {
        var fixture = new PluginFixture();
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var spy = fixture.player("Spy");
        var demoted = fixture.player("Demoted");
        var state = mock(PlayerState.class);
        when(state.socialSpy(any())).thenReturn(true);
        when(spy.hasPermission("vetrachat.socialspy")).thenReturn(true);
        when(alice.hasPermission("vetrachat.socialspy")).thenReturn(true);
        var moderation = mock(ModerationService.class);
        when(moderation.review(any(), anyString())).thenReturn("Hello");
        var conversations = new PrivateMessageService(state, new Messages(fixture.plugin), moderation);
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayerExact("Bob")).thenReturn(bob);
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.List.of(alice, bob, spy, demoted));
            conversations.sendTo(alice, "Bob", "Hello");
            for (var player : java.util.List.of(alice, bob, spy)) verify(player).sendMessage(any(Component.class));
            verify(demoted, never()).sendMessage(any(Component.class));
        }
    }
}
