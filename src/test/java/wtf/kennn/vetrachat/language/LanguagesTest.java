package wtf.kennn.vetrachat.language;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import wtf.kennn.vetrachat.PluginFixture;
import wtf.kennn.vetrachat.game.GameType;
import wtf.kennn.vetrachat.game.RoundFactory;
import wtf.kennn.vetrachat.message.Messages;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LanguagesTest {
    @TempDir Path directory;
    private final PluginFixture fixture = new PluginFixture();

    @BeforeEach void setUp() {
        when(fixture.plugin.getDataFolder()).thenReturn(directory.toFile());
    }

    private TreeSet<String> placeholders(String text) {
        var found = new TreeSet<String>();
        var matcher = Pattern.compile("\\{[a-z]+}").matcher(text);
        while (matcher.find()) found.add(matcher.group());
        return found;
    }

    @Test void everyLanguageHasTheSameTextsAndPlaceholders() {
        var languages = new Languages(fixture.plugin);
        var english = languages.keys("en");
        for (String code : Languages.CODES) {
            assertEquals(new TreeSet<>(english), new TreeSet<>(languages.keys(code)), code);
            for (String key : english) {
                assertEquals(placeholders(languages.builtIn("en", key)), placeholders(languages.builtIn(code, key)), code + " " + key);
                if (key.startsWith("help.commands.")) assertTrue(languages.builtIn(code, key).contains(" :: "), code + " " + key);
            }
        }
    }

    @Test void everyLanguageHasValidGameEntries() {
        for (String code : Languages.CODES) {
            for (GameType type : GameType.values()) {
                if (!type.usesEntries()) continue;
                var entries = fixture.config.getStringList(RoundFactory.entriesPath(type, code));
                assertFalse(entries.isEmpty(), code + " " + type);
                for (String entry : entries) assertNull(RoundFactory.problem(type, entry), entry);
            }
        }
    }

    @Test void playersUseTheirOwnLanguageAndOthersTheDefault() {
        var languages = new Languages(fixture.plugin);
        var player = fixture.player("Alice");
        when(player.locale()).thenReturn(Locale.forLanguageTag("pt-BR"));
        assertEquals("pt", languages.code(player));
        when(player.locale()).thenReturn(Locale.GERMAN);
        fixture.config.set("language.default", "es");
        assertEquals("es", languages.code(player));
        assertEquals("es", languages.code(mock(CommandSender.class)));
        when(player.locale()).thenReturn(Locale.ENGLISH);
        assertEquals("en", languages.code(player));
        fixture.config.set("language.use-client-language", false);
        assertEquals("es", languages.code(player));
        fixture.config.set("language.default", "klingon");
        assertEquals("en", languages.code(player));
    }

    @Test void sharedValuesAreTranslatedForEachViewer() {
        var messages = new Messages(fixture.plugin);
        for (var expected : Map.of("es", "permanente. Motivo: Sin motivo.", "en", "permanent. Reason: No reason provided.").entrySet()) {
            var player = fixture.player("Alice");
            when(player.locale()).thenReturn(Locale.forLanguageTag(expected.getKey()));
            messages.sendTemplate(player, "messages.mute-details", Map.of(
                    "duration", Messages.duration(0, 0), "reason", Messages.reason("")));
            var sent = ArgumentCaptor.forClass(Component.class);
            verify(player).sendMessage(sent.capture());
            String text = PlainTextComponentSerializer.plainText().serialize(sent.getValue());
            assertTrue(text.endsWith(expected.getValue()), text);
        }
    }

    @Test void editedFilesAreKeptCompletedAndNeverOverwrittenWhenBroken() throws Exception {
        var languages = new Languages(fixture.plugin);
        languages.load();
        Path spanish = directory.resolve("lang/es.yml");
        assertTrue(Files.readString(spanish).contains("# VetraChat - Español"));

        Files.writeString(spanish, "messages:\n  muted: 'Shh'\n");
        languages.load();
        assertEquals("Shh", languages.text("es", "messages.muted"));
        var completed = YamlConfiguration.loadConfiguration(spanish.toFile());
        assertEquals("Shh", completed.getString("messages.muted"));
        assertEquals("sí", completed.getString("menus.yes"));

        String broken = "messages:\n  muted: 'Shh\n bad: [";
        Files.writeString(spanish, broken);
        languages.load();
        assertEquals(languages.builtIn("es", "messages.muted"), languages.text("es", "messages.muted"));
        assertEquals(broken, Files.readString(spanish));
    }

    @Test void oldConfigurationKeepsOnlyEditedTexts() throws Exception {
        var old = new YamlConfiguration();
        old.setDefaults(fixture.config);
        var languages = new Languages(fixture.plugin);
        old.set("language.default", "es");
        old.set("messages.muted", languages.builtIn("en", "messages.muted"));
        old.set("messages.usage-channel", "{prefix}&7Usage: &6/channel <global|local|staff>");
        old.set("messages.locked", "Cerrado");
        old.set("messages.channel-vip", "Hablas en VIP");
        old.set("menus.back", "Atrás");
        old.set("games.types.trivia.entries", List.of("Uno? = 1"));
        old.set("games.types.typing.entries", fixture.config.getStringList("games.types.typing.entries.en"));
        old.set("games.interval-seconds", 90);
        old.save(directory.resolve("config.yml").toFile());
        when(fixture.plugin.getConfig()).thenReturn(old);
        languages.load();
        LegacyTexts.migrate(fixture.plugin, languages);

        var restored = new Languages(fixture.plugin);
        restored.load();
        assertEquals("Cerrado", restored.text("es", "messages.locked"));
        assertEquals("Hablas en VIP", restored.text("es", "messages.channel-vip"));
        assertEquals("Atrás", restored.text("es", "menus.back"));
        for (String key : List.of("messages.muted", "messages.usage-channel")) {
            assertEquals(restored.builtIn("es", key), restored.text("es", key));
        }
        assertFalse(old.contains("messages"));
        assertFalse(old.contains("menus"));
        assertEquals(List.of("Uno? = 1"), old.getStringList("games.types.trivia.entries.es"));
        assertEquals(fixture.config.getStringList("games.types.typing.entries.es"), old.getStringList("games.types.typing.entries.es"));
        assertEquals(90, old.getInt("games.interval-seconds"));
        assertTrue(Files.readString(directory.resolve("config-before-languages.yml")).contains("Cerrado"));
        verify(fixture.plugin).saveConfig();
        LegacyTexts.migrate(fixture.plugin, restored);
        verify(fixture.plugin).saveConfig();
    }
}
