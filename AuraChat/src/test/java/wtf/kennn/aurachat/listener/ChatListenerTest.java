package wtf.kennn.aurachat.listener;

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
import wtf.kennn.aurachat.PluginFixture;
import wtf.kennn.aurachat.chat.ChatFormatter;
import wtf.kennn.aurachat.message.Messages;
import wtf.kennn.aurachat.messaging.PrivateMessageService;
import wtf.kennn.aurachat.moderation.ModerationService;
import wtf.kennn.aurachat.storage.PlayerState;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatListenerTest {
    private final PluginFixture fixture = new PluginFixture();
    private final PlayerState state = mock(PlayerState.class);
    private final Messages messages = mock(Messages.class);
    private final ModerationService moderation = mock(ModerationService.class);
    private final ChatFormatter formatter = mock(ChatFormatter.class);
    private final PrivateMessageService conversations = mock(PrivateMessageService.class);
    private final ChatListener listener = new ChatListener(fixture.plugin, state, messages, moderation, formatter, conversations);

    @Test void synchronousChatPreservesOtherRecipientsAndConsole() {
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var console = mock(Audience.class);
        var viewers = new HashSet<Audience>(java.util.List.of(alice, bob, console));
        var event = mock(AsyncChatEvent.class);
        when(event.getPlayer()).thenReturn(alice);
        when(event.message()).thenReturn(Component.text("Hello"));
        when(event.viewers()).thenReturn(viewers);
        when(moderation.canSpeak(alice, "Hello")).thenReturn(true);
        when(state.ignores(bob.getUniqueId(), alice.getUniqueId())).thenReturn(true);
        when(formatter.format(alice, Component.text("Hello"))).thenReturn(Component.text("Rendered"));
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
}
