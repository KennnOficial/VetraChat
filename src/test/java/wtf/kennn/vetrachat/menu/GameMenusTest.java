package wtf.kennn.vetrachat.menu;

import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.chat.ChannelService;
import wtf.kennn.vetrachat.game.GameService;
import wtf.kennn.vetrachat.message.Messages;
import wtf.kennn.vetrachat.storage.PlayerState;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GameMenusTest {
    private static final String ENTRIES = "games.types.trivia.entries.en";
    private final PluginFixture fixture = new PluginFixture();
    private final Player player = fixture.player("Owner");
    private final Messages messages = new Messages(fixture.plugin);
    private final ChannelMenus base = spy(new ChannelMenus(fixture.plugin,
            new ChannelService(fixture.plugin, mock(PlayerState.class)), mock(PlayerState.class), messages));
    private final GameMenus menus = new GameMenus(fixture.plugin, base, mock(GameService.class), messages);
    private ChannelMenus.Menu shown;

    @SuppressWarnings("unchecked")
    private void click(int slot) throws Exception {
        var actions = ChannelMenus.Menu.class.getDeclaredField("actions");
        actions.setAccessible(true);
        Runnable action = ((Map<Integer, Runnable>) actions.get(shown)).get(slot);
        assertNotNull(action, "slot " + slot);
        action.run();
    }

    @Test void entriesCanBeAddedEditedAndDeletedFromTheMenu() throws Exception {
        when(player.hasPermission("vetrachat.admin")).thenReturn(true);
        fixture.config.set(ENTRIES, List.of("One? = 1"));
        doAnswer(call -> shown = call.getArgument(1)).when(base).show(any(), any());
        ArgumentCaptor<Consumer<String>> input = ArgumentCaptor.captor();
        doNothing().when(base).prompt(any(), anyString(), input.capture(), any());
        try (var bukkit = mockStatic(Bukkit.class);
             var items = mockConstruction(ItemStack.class, (item, context) ->
                     when(item.getItemMeta()).thenReturn(mock(ItemMeta.class)))) {
            bukkit.when(() -> Bukkit.createInventory(any(), anyInt(), any(net.kyori.adventure.text.Component.class)))
                    .thenAnswer(call -> mock(Inventory.class));
            menus.open(player);
            click(28);
            click(22); // en
            click(50);
            assertThrows(IllegalArgumentException.class, () -> input.getValue().accept("no answer"));
            input.getValue().accept(" Two? = 2 ");
            assertEquals(List.of("One? = 1", "Two? = 2"), fixture.config.getStringList(ENTRIES));
            click(0);
            click(29);
            input.getValue().accept("Uno? = 1");
            assertEquals(List.of("Uno? = 1", "Two? = 2"), fixture.config.getStringList(ENTRIES));
            click(1);
            click(33);
            assertEquals(List.of("Uno? = 1"), fixture.config.getStringList(ENTRIES));
            verify(fixture.plugin, times(3)).saveConfig();

            // Every game screen opens.
            for (int slot : new int[]{16, 29, 30, 31, 32, 34}) {
                menus.open(player);
                click(slot);
            }
        }
    }

    @Test void languagesCanBeEditedAndChosenFromTheMenu(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        when(fixture.plugin.getDataFolder()).thenReturn(directory.toFile());
        when(player.hasPermission("vetrachat.admin")).thenReturn(true);
        messages.languages().load();
        doAnswer(call -> shown = call.getArgument(1)).when(base).show(any(), any());
        ArgumentCaptor<Consumer<String>> input = ArgumentCaptor.captor();
        doNothing().when(base).prompt(any(), anyString(), input.capture(), any());
        try (var bukkit = mockStatic(Bukkit.class);
             var items = mockConstruction(ItemStack.class, (item, context) ->
                     when(item.getItemMeta()).thenReturn(mock(ItemMeta.class)))) {
            bukkit.when(() -> Bukkit.createInventory(any(), anyInt(), any(net.kyori.adventure.text.Component.class)))
                    .thenAnswer(call -> mock(Inventory.class));
            new LanguageMenus(fixture.plugin, base, messages).open(player);
            click(20);
            click(53);
            click(45);
            click(0);
            input.getValue().accept("Texto nuevo");
            String first = messages.languages().keys("es").get(1);
            var saved = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(directory.resolve("lang/es.yml").toFile());
            assertEquals("Texto nuevo", saved.getString(first));
            click(50);
            assertEquals("es", fixture.config.getString("language.default"));
        }
    }

    @Test void menuRequiresAdminPermission() {
        menus.open(player);
        verify(base, never()).show(any(), any());
    }
}
