package wtf.kennn.vetrachat.message;

import java.util.LinkedHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import wtf.kennn.vetrachat.PluginFixture;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MessagesTest {
    @Test void insertsUserTextWithoutExpandingItsPlaceholders() {
        PluginFixture fixture = new PluginFixture();
        Messages messages = new Messages(fixture.plugin);
        messages.languages().put("en", "messages.private-sent", "{message} | {sender}");
        var values = new LinkedHashMap<String, Component>();
        values.put("message", Component.text("Hello {sender} &c<red>"));
        values.put("sender", Component.text("Alice"));
        CommandSender recipient = mock(CommandSender.class);
        messages.sendTemplate(recipient, "messages.private-sent", values);
        var result = ArgumentCaptor.forClass(Component.class);
        verify(recipient).sendMessage(result.capture());
        assertEquals("Hello {sender} &c<red> | Alice",
                PlainTextComponentSerializer.plainText().serialize(result.getValue()));
    }

    @Test void defaultPrefixIsOrangeAndExistingMessagesKeepTheirText() {
        PluginFixture fixture = new PluginFixture();
        Messages messages = new Messages(fixture.plugin);
        String rendered = LegacyComponentSerializer.legacyAmpersand()
                .serialize(messages.configured(mock(CommandSender.class), "messages.reloaded"));
        assertTrue(rendered.contains("&6&lVetraChat"));
        messages.languages().put("en", "messages.reloaded", "&dMy original message");
        assertEquals("My original message", PlainTextComponentSerializer.plainText()
                .serialize(messages.configured(mock(CommandSender.class), "messages.reloaded")));
    }
}
