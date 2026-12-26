package wtf.kennn.vetrachat.command;

import java.nio.file.Path;
import org.bukkit.command.Command;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.chat.ChannelService;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class ChannelCommandTest {
    @TempDir Path directory;

    @Test void inlineStaffChatRestoresPreviousChannelEvenWhenSendingFails() {
        var fixture = new PluginFixture();
        when(fixture.plugin.getDataFolder()).thenReturn(directory.toFile());
        var state = new PlayerState(fixture.plugin);
        var alice = fixture.player("Alice");
        when(alice.hasPermission("vetrachat.channel.staff")).thenReturn(true);
        state.channel(alice.getUniqueId(), "local");
        var handler = new ChannelCommand(new ChannelService(fixture.plugin, state), state, mock(Messages.class));
        var command = mock(Command.class);
        when(command.getName()).thenReturn("staffchat");
        doAnswer(call -> {
            assertEquals("staff", state.channel(alice.getUniqueId()));
            throw new IllegalStateException("send failed");
        }).when(alice).chat("Secret");
        assertThrows(IllegalStateException.class, () -> handler.onCommand(alice, command, "sc", new String[]{"Secret"}));
        assertEquals("local", state.channel(alice.getUniqueId()));
    }
}
