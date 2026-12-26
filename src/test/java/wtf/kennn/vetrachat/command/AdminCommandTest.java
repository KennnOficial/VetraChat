package wtf.kennn.vetrachat.command;

import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.command.Command;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.message.Messages;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminCommandTest {
    @Test void adminEntryIsPermissionProtectedAndWorksThroughAlias() {
        var fixture = new PluginFixture();
        var player = fixture.player("Alice");
        var messages = new Messages(fixture.plugin);
        var command = new RootCommand(messages, new HelpMenu(messages), () -> {});
        AtomicInteger opens = new AtomicInteger();
        command.adminMenu(viewer -> opens.incrementAndGet());
        command.onCommand(player, mock(Command.class), "vchat", new String[]{"admin"});
        assertEquals(0, opens.get());
        when(player.hasPermission("vetrachat.admin")).thenReturn(true);
        command.onCommand(player, mock(Command.class), "vchat", new String[]{"admin"});
        assertEquals(1, opens.get());
    }
}
