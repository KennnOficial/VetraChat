package wtf.kennn.vetrachat.listener;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashSet;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.chat.ChatFormatter;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.messaging.PrivateMessageService;
import wtf.kennn.vetrachat.moderation.ModerationService;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatListenerTest {
    private final PluginFixture fixture = new PluginFixture();
    private final PlayerState state = mock(PlayerState.class);
    private final Messages messages = mock(Messages.class);
    private final ModerationService moderation = mock(ModerationService.class);
    private final ChatFormatter formatter = mock(ChatFormatter.class);
    private final PrivateMessageService conversations = mock(PrivateMessageService.class);
    private final wtf.kennn.vetrachat.game.GameService games = mock(wtf.kennn.vetrachat.game.GameService.class);
    private final ChatListener listener = new ChatListener(fixture.plugin, state, messages, moderation, formatter, conversations, games);

    @Test void synchronousChatPreservesOtherRecipientsAndConsole() {
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var console = mock(Audience.class);
        var viewers = new HashSet<Audience>(java.util.List.of(alice, bob, console));
        var event = mock(AsyncChatEvent.class);
        when(event.getPlayer()).thenReturn(alice);
        when(state.channel(alice.getUniqueId())).thenReturn("global");
        when(alice.hasPermission("vetrachat.channel.global")).thenReturn(true);
        when(event.message()).thenReturn(Component.text("Hello"));
        when(event.viewers()).thenReturn(viewers);
        when(moderation.review(alice, "Hello")).thenReturn("Hello");
        when(state.ignores(bob.getUniqueId(), alice.getUniqueId())).thenReturn(true);
        when(formatter.format(eq(alice), eq(Component.text("Hello")), eq("global"), any())).thenReturn(Component.text("Rendered"));
        listener.onChat(event);
        assertEquals(java.util.Set.of(alice, console), viewers);
        verify(event).renderer(any(ChatRenderer.class));
        verify(event, never()).setCancelled(true);
    }

    @Test void timedOutTaskCannotChangeEventWhenExecutedLate() throws Exception {
        var server = mock(Server.class);
        var scheduler = mock(BukkitScheduler.class);
        when(fixture.plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);
        Future<Object> pending = mock(Future.class);
        when(pending.get(anyLong(), eq(TimeUnit.SECONDS))).thenThrow(new TimeoutException());
        when(scheduler.callSyncMethod(eq(fixture.plugin), any())).thenAnswer(call -> pending);
        var event = mock(AsyncChatEvent.class);
        var alice = fixture.player("Alice");
        when(event.isAsynchronous()).thenReturn(true);
        when(event.getPlayer()).thenReturn(alice);
        when(state.channel(alice.getUniqueId())).thenReturn("global");
        when(alice.hasPermission("vetrachat.channel.global")).thenReturn(true);
        when(state.isLocked()).thenReturn(true);
        listener.onChat(event);
        verify(event).setCancelled(true);
        verify(pending).cancel(false);
        var task = ArgumentCaptor.forClass(Callable.class);
        verify(scheduler).callSyncMethod(eq(fixture.plugin), task.capture());
        clearInvocations(event);
        task.getValue().call();
        verify(event, never()).renderer(any());
        verify(event, never()).setCancelled(anyBoolean());
    }
    @Test void winningAnswerSkipsAntispamAndIsNotShownButMutedAndStaffMessagesNeverPlay() {
        var alice = fixture.player("Alice");
        when(alice.hasPermission(anyString())).thenReturn(true);
        when(state.channel(alice.getUniqueId())).thenReturn("global");
        when(games.answer(eq(alice), eq("Mars"), anyLong())).thenReturn(true);
        var event = mock(AsyncChatEvent.class);
        when(event.getPlayer()).thenReturn(alice);
        when(event.message()).thenReturn(Component.text("Mars"));
        listener.onChat(event);
        verify(event).setCancelled(true);
        verifyNoInteractions(moderation);
        clearInvocations(games);
        when(state.isMuted(alice.getUniqueId())).thenReturn(true);
        listener.onChat(event);
        when(state.isMuted(alice.getUniqueId())).thenReturn(false);
        when(state.channel(alice.getUniqueId())).thenReturn("staff");
        listener.onChat(event);
        verifyNoInteractions(games);
        verify(moderation, times(2)).review(alice, "Mars");
    }

    @Test void lostPrivateChannelAccessNeverResendsTheMessageToGlobal() {
        var alice = fixture.player("Alice");
        when(state.channel(alice.getUniqueId())).thenReturn("deleted-room");
        when(alice.hasPermission("vetrachat.channel.global")).thenReturn(true);
        var event = mock(AsyncChatEvent.class);
        when(event.getPlayer()).thenReturn(alice);
        listener.onChat(event);
        verify(event).setCancelled(true);
        verify(event, never()).renderer(any());
        verify(state).channel(alice.getUniqueId(), "global");
        verifyNoInteractions(formatter);
    }
}
