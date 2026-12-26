package wtf.kennn.vetrachat.command;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.moderation.StaffAlerts;
import wtf.kennn.vetrachat.storage.MuteHistory;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MuteCommandTest {
    @TempDir Path directory;
    private final PluginFixture fixture = new PluginFixture();
    private final Messages messages = mock(Messages.class);
    private final StaffAlerts alerts = mock(StaffAlerts.class);
    private final Command command = mock(Command.class);
    private final Player staff = fixture.player("Staff");
    private final OfflinePlayer bob = mock(OfflinePlayer.class);
    private final UUID bobId = UUID.randomUUID();
    private PlayerState state;
    private MuteHistory history;

    @BeforeEach void setUp() {
        when(fixture.plugin.getDataFolder()).thenReturn(directory.toFile());
        when(messages.allowed(any(), anyString())).thenReturn(true);
        when(bob.getUniqueId()).thenReturn(bobId);
        when(bob.getName()).thenReturn("Bob");
        state = new PlayerState(fixture.plugin);
        history = new MuteHistory(fixture.plugin);
    }

    private void run(boolean mute, String... args) {
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getOfflinePlayerIfCached("Bob")).thenReturn(bob);
            new MuteCommand(state, messages, history, alerts, mute).onCommand(staff, command, "mute", args);
        }
    }

    @Test void offlineMuteIsStoredRecordedAndLifted() {
        run(true, "Bob", "1h", "Spam", "constante");
        assertTrue(state.isMuted(bobId));
        verify(alerts).send(eq("alert-mute"), anyMap(), eq(staff));
        var restored = new PlayerState(fixture.plugin);
        restored.load();
        assertTrue(restored.takeOfflineMute(bobId));
        run(false, "Bob");
        assertFalse(state.isMuted(bobId));
        run(false, "Bob");
        verify(messages).tell(staff, "not-muted");

        var saved = new MuteHistory(fixture.plugin);
        saved.load();
        List<MuteHistory.Entry> entries = saved.of(bobId);
        assertEquals(2, entries.size());
        assertFalse(entries.get(0).mute());
        assertTrue(entries.get(1).mute());
        assertEquals("Spam constante", entries.get(1).reason());
        assertEquals("Staff", entries.get(1).staff());
        assertEquals(3_600_000, entries.get(1).expires() - entries.get(1).at());
    }

    @Test void unknownPlayersOperatorsAndBadDurationsAreRejected() {
        run(true, "Nobody");
        verify(messages).tell(staff, "unknown-player");
        run(true, "Bob", "soon");
        verify(messages).tell(staff, "invalid-duration");
        when(bob.isOp()).thenReturn(true);
        run(true, "Bob");
        verify(messages).tell(staff, "exempt");
        assertFalse(state.isMuted(bobId));
        assertTrue(history.of(bobId).isEmpty());
    }

    @Test void historyKeepsOnlyTheNewestEntries() {
        fixture.config.set("history.max-entries", 2);
        for (int at = 1; at <= 3; at++) history.add(bobId, new MuteHistory.Entry(true, at, "Staff", 0, "r"));
        assertEquals(List.of(3L, 2L), history.of(bobId).stream().map(MuteHistory.Entry::at).toList());
    }
}
