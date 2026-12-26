package wtf.kennn.vetrachat.command;

import java.util.List;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.message.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HelpMenuTest {
    private String output(CommandSender sender) {
        var lines = ArgumentCaptor.forClass(Component.class);
        verify(sender, atLeastOnce()).sendMessage(lines.capture());
        return String.join("\n", lines.getAllValues().stream()
                .map(PlainTextComponentSerializer.plainText()::serialize).toList());
    }

    @Test void helpShowsOnlyAuthorizedCommands() {
        CommandSender sender = mock(CommandSender.class);
        when(sender.hasPermission("vetrachat.msg")).thenReturn(true);
        when(sender.hasPermission("vetrachat.ignore")).thenReturn(true);
        new HelpMenu(new Messages(new PluginFixture().plugin)).show(sender);
        String text = output(sender);
        assertTrue(text.contains("/vetrachat help"));
        assertTrue(text.contains("/msg <player> <message>"));
        assertTrue(text.contains("/reply <message>"));
        assertTrue(text.contains("/ignore <player>"));
        assertFalse(text.contains("/mute"));
        assertFalse(text.contains("/chat lock"));
        assertFalse(text.contains("/vetrachat reload"));
    }

    @Test void rootAndHelpBothShowHelpAndCompletionRespectsPermissions() {
        CommandSender sender = mock(CommandSender.class);
        Command command = mock(Command.class);
        when(command.getName()).thenReturn("vetrachat");
        Messages messages = new Messages(new PluginFixture().plugin);
        RootCommand commands = new RootCommand(messages, new HelpMenu(messages), () -> {});
        assertTrue(commands.onCommand(sender, command, "vetrachat", new String[0]));
        assertTrue(commands.onCommand(sender, command, "vetrachat", new String[]{"help"}));
        assertTrue(output(sender).contains("Command Help"));
        assertEquals(List.of("help"), commands.onTabComplete(sender, command, "vetrachat", new String[]{""}));
        when(sender.hasPermission("vetrachat.admin")).thenReturn(true);
        assertEquals(List.of("help", "admin", "reload"), commands.onTabComplete(sender, command, "vetrachat", new String[]{""}));
        new HelpMenu(new Messages(new PluginFixture().plugin)).show(sender);
        assertTrue(output(sender).contains("/vetrachat reload"));
    }
}
