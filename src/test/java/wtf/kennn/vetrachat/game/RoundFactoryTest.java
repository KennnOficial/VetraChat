package wtf.kennn.vetrachat.game;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import wtf.kennn.vetrachat.PluginFixture;
import static org.junit.jupiter.api.Assertions.*;

class RoundFactoryTest {
    private final PluginFixture fixture = new PluginFixture();
    private final RoundFactory rounds = new RoundFactory(fixture.plugin, new Random());

    private void entries(GameType type, String... entries) {
        fixture.config.set(RoundFactory.entriesPath(type, "en"), List.of(entries));
    }

    @Test void everyDefaultGameIsPlayable() {
        for (GameType type : GameType.values()) {
            var round = rounds.create(type, null);
            assertNotNull(round, type.id());
            assertTrue(round.accepts(round.answers().getFirst()), type.id());
            if (type.usesEntries()) {
                assertEquals(fixture.config.getStringList(RoundFactory.entriesPath(type, "en")).size(), rounds.entries(type).size(), type.id());
            }
        }
    }

    @Test void triviaAcceptsAlternativesAndIgnoresAccentsCaseAndPunctuation() {
        entries(GameType.TRIVIA, "¿2 + 2 = 4? = Sí; claro que sí");
        var round = rounds.create(GameType.TRIVIA, null);
        assertEquals("¿2 + 2 = 4?", round.prompt());
        for (String text : List.of("si", " SÍ!! ", "¡Claro  que si!")) assertTrue(round.accepts(text), text);
        for (String text : List.of("no", "", "...", "si claro")) assertFalse(round.accepts(text), text);
    }

    @Test void invalidEntriesAreSkipped() {
        entries(GameType.TRIVIA, "no answer", "empty =", "= answer", "x = ;");
        assertNull(rounds.create(GameType.TRIVIA, null));
        entries(GameType.COMPLETE, "a", "");
        assertNull(rounds.create(GameType.COMPLETE, null));
    }

    @RepeatedTest(20) void completeHidesSomeLettersAndAcceptsOtherWordsThatFit() {
        entries(GameType.COMPLETE, "gato", "pato");
        var round = rounds.create(GameType.COMPLETE, null);
        String shown = round.prompt().replace(" ", "");
        assertEquals(2, shown.chars().filter(letter -> letter == '_').count());
        for (String word : List.of("gato", "pato")) {
            assertEquals(word.matches(shown.replace('_', '.')), round.accepts(word), round.prompt());
        }
    }

    @RepeatedTest(20) void unscrambleKeepsLettersAndAcceptsAnagrams() {
        entries(GameType.UNSCRAMBLE, "roma", "amor");
        var round = rounds.create(GameType.UNSCRAMBLE, null);
        assertEquals("amor", round.prompt().chars().sorted().collect(StringBuilder::new,
                StringBuilder::appendCodePoint, StringBuilder::append).toString());
        assertTrue(round.accepts("roma") && round.accepts("amor"));
    }

    @RepeatedTest(20) void mathNeverGoesNegativeAndMatchesItsPrompt() {
        var round = rounds.create(GameType.MATH, null);
        String[] parts = round.prompt().split(" ");
        int first = Integer.parseInt(parts[0]);
        int second = Integer.parseInt(parts[2]);
        int expected = switch (parts[1]) {
            case "x" -> first * second;
            case "-" -> first - second;
            default -> first + second;
        };
        assertTrue(expected >= 0);
        assertTrue(round.accepts(String.valueOf(expected)));
    }
}
