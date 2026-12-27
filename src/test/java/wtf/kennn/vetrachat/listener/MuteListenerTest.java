package wtf.kennn.vetrachat.listener;

import org.bukkit.Server;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.moderation.ModerationService;
import wtf.kennn.vetrachat.moderation.StaffAlerts;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.mockito.Mockito.*;

class MuteListenerTest {
    private final PluginFixture fixture = new PluginFixture();
    private final PlayerState state = mock(PlayerState.class);
    private final ModerationService moderation = mock(ModerationService.class);
    private final StaffAlerts alerts = mock(StaffAlerts.class);
    private final Server server = mock(Server.class);
    private final Player player = fixture.player("Alice");
    private final MuteListener listener = new MuteListener(fixture.plugin, state, moderation, alerts);

    @BeforeEach void setUp() {
        when(fixture.plugin.getServer()).thenReturn(server);
    }

    private PlayerCommandPreprocessEvent send(String text) {
        var event = mock(PlayerCommandPreprocessEvent.class);
        when(event.getMessage()).thenReturn(text);
        when(event.getPlayer()).thenReturn(player);
        listener.onCommand(event);
        return event;
    }

    @Test void mutedPlayersCannotTalkThroughCommands() {
        when(state.isMuted(player.getUniqueId())).thenReturn(true);
        verify(send("/me hola")).setCancelled(true);
        verify(send("/minecraft:MSG Bob hola")).setCancelled(true);
        verify(send("/spawn"), never()).setCancelled(true);
        verify(send("/"), never()).setCancelled(true);
        verify(moderation, times(2)).explainMute(player);
    }

    @Test void filterChecksForeignCommandsButLeavesOwnOnesToTheirService() {
        verify(send("/me spam.com")).setCancelled(true);
        var own = mock(PluginCommand.class);
        when(own.getPlugin()).thenReturn(fixture.plugin);
        when(server.getPluginCommand("msg")).thenReturn(own);
        clearInvocations(moderation);
        verify(send("/msg Bob spam.com"), never()).setCancelled(true);
        verifyNoInteractions(moderation);
        when(moderation.passesFilter(player, "hola")).thenReturn(true);
        verify(send("/me hola"), never()).setCancelled(true);
    }

    @Test void offlineMuteIsLiftedOnJoinOnlyForExemptPlayers() {
        var event = mock(PlayerJoinEvent.class);
        when(event.getPlayer()).thenReturn(player);
        when(state.takeOfflineMute(player.getUniqueId())).thenReturn(true);
        listener.onJoin(event);
        verify(state, never()).setMuted(any(), anyBoolean());
        when(player.hasPermission("vetrachat.mute.exempt")).thenReturn(true);
        listener.onJoin(event);
        verify(state).setMuted(player.getUniqueId(), false);
        verify(alerts).send(eq("alert-exempt"), anyMap(), isNull());
    }
}
