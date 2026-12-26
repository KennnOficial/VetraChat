package wtf.kennn.vetrachat.chat;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.ConsoleCommandSender;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class ChannelServiceTest {
    @Test void localRangeWorldStaffPermissionsAndIgnoresAreEnforced() {
        var fixture = new PluginFixture();
        var state = mock(PlayerState.class);
        var channels = new ChannelService(fixture.plugin, state);
        var alice = fixture.player("Alice");
        var bob = fixture.player("Bob");
        var world = mock(World.class);
        when(alice.getWorld()).thenReturn(world);
        when(bob.getWorld()).thenReturn(world);
        when(alice.getLocation()).thenReturn(new Location(world, 0, 0, 0));
        when(bob.getLocation()).thenReturn(new Location(world, 100, 0, 0));
        assertTrue(channels.canReceive(alice, bob, "local"));
        when(bob.getLocation()).thenReturn(new Location(world, 101, 0, 0));
        assertFalse(channels.canReceive(alice, bob, "local"));
        when(bob.getWorld()).thenReturn(mock(World.class));
        assertFalse(channels.canReceive(alice, bob, "local"));
        assertFalse(channels.canReceive(alice, bob, "staff"));
        when(bob.hasPermission("vetrachat.channel.staff")).thenReturn(true);
        assertTrue(channels.canReceive(alice, bob, "staff"));
        assertTrue(channels.canReceive(alice, mock(ConsoleCommandSender.class), "staff"));
        when(state.ignores(bob.getUniqueId(), alice.getUniqueId())).thenReturn(true);
        assertFalse(channels.canReceive(alice, bob, "staff"));
        when(alice.hasPermission("vetrachat.channel.staff")).thenReturn(true);
        fixture.config.set("channels.staff.enabled", false);
        assertFalse(channels.available(alice, "staff"));
    }
}
