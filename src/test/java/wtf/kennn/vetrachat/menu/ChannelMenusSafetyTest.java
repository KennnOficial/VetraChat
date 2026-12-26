package wtf.kennn.vetrachat.menu;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.chat.ChannelService;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChannelMenusSafetyTest {
    private final PluginFixture fixture = new PluginFixture();
    private final PlayerState state = mock(PlayerState.class);
    private final ChannelMenus menus = new ChannelMenus(fixture.plugin,
            new ChannelService(fixture.plugin, state), state, new Messages(fixture.plugin));

    @Test void inventoryClicksAndDragsCannotExtractItemsAndQueuedActionsRecheckPermission() throws Exception {
        Player player = fixture.player("Owner");
        Class<?> type = Class.forName("wtf.kennn.vetrachat.menu.ChannelMenus$Menu");
        var constructor = type.getDeclaredConstructor(Player.class, boolean.class);
        constructor.setAccessible(true);
        InventoryHolder holder = (InventoryHolder) constructor.newInstance(player, true);
        AtomicInteger changes = new AtomicInteger();
        var actions = type.getDeclaredField("actions");
        actions.setAccessible(true);
        ((Map<Integer, Runnable>) actions.get(holder)).put(0, changes::incrementAndGet);
        Inventory top = mock(Inventory.class);
        when(top.getHolder()).thenReturn(holder);
        InventoryView view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(top);
        when(player.getOpenInventory()).thenReturn(view);
        var click = mock(InventoryClickEvent.class);
        when(click.getView()).thenReturn(view);
        when(click.getWhoClicked()).thenReturn(player);
        when(click.getRawSlot()).thenReturn(0);
        menus.click(click);
        verify(click).setCancelled(true);
        assertEquals(0, changes.get());
        var drag = mock(InventoryDragEvent.class);
        when(drag.getView()).thenReturn(view);
        menus.drag(drag);
        verify(drag).setCancelled(true);

        var server = mock(Server.class);
        var scheduler = mock(BukkitScheduler.class);
        when(fixture.plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);
        when(player.isOnline()).thenReturn(true);
        when(player.hasPermission("vetrachat.admin")).thenReturn(true);
        menus.click(click);
        var queued = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTask(eq(fixture.plugin), queued.capture());
        when(player.hasPermission("vetrachat.admin")).thenReturn(false);
        queued.getValue().run();
        assertEquals(0, changes.get());
        when(player.hasPermission("vetrachat.admin")).thenReturn(true);
        queued.getValue().run();
        assertEquals(1, changes.get());
    }

    @Test void promptedTextNeverBecomesPublicAndCannotEditAfterPermissionRevocation() throws Exception {
        var player = fixture.player("Owner");
        Class<?> type = Class.forName("wtf.kennn.vetrachat.menu.ChannelMenus$Input");
        var constructor = type.getDeclaredConstructor(Consumer.class, Runnable.class);
        constructor.setAccessible(true);
        AtomicInteger changes = new AtomicInteger();
        Object input = constructor.newInstance((Consumer<String>) value -> changes.incrementAndGet(), (Runnable) () -> {});
        var field = ChannelMenus.class.getDeclaredField("pending");
        field.setAccessible(true);
        ((Map<UUID, Object>) field.get(menus)).put(player.getUniqueId(), input);
        var server = mock(Server.class);
        var scheduler = mock(BukkitScheduler.class);
        when(fixture.plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);
        when(player.isOnline()).thenReturn(true);
        var event = mock(AsyncChatEvent.class);
        when(event.getPlayer()).thenReturn(player);
        when(event.message()).thenReturn(Component.text("secret-format"));
        menus.input(event);
        verify(event).setCancelled(true);
        var task = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTask(eq(fixture.plugin), task.capture());
        task.getValue().run();
        assertEquals(0, changes.get());
    }
}
