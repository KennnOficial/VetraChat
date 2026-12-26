package wtf.kennn.vetrachat.moderation;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import wtf.kennn.vetrachat.PluginFixture;
import static org.junit.jupiter.api.Assertions.*;

class ContentFilterTest {
    private final PluginFixture fixture = new PluginFixture();
    private final ContentFilter filter = new ContentFilter(fixture.plugin);

    @ParameterizedTest
    @ValueSource(strings = {"play.example.net", "ven a PLAY.Example.COM ya", "https://algo.es/x", "www.algo.dev",
            "foo.com.mx", "ip 192.168.1.20:25565", "discord.gg/abc", "foo.com."})
    void detectsAdvertising(String text) {
        assertEquals(ContentFilter.Violation.ADVERTISING, filter.inspect(text).violation());
    }

    @ParameterizedTest
    @ValueSource(strings = {"hola.que tal", "ok.me voy", "eso.es todo", "version 1.21.4", "bueno... vale", "3.5 de 10", "a.b.c", ""})
    void leavesNormalTextAlone(String text) {
        assertNull(filter.inspect(text).violation());
        assertEquals(text, filter.inspect(text).censored());
    }

    @Test void allowedDomainsCoverSubdomainsButNotLookalikes() {
        fixture.config.set("filter.advertising.allowed-domains", List.of("vetra.net"));
        assertNull(filter.inspect("https://tienda.vetra.net/x y vetra.net").violation());
        assertNotNull(filter.inspect("notvetra.net").violation());
        assertEquals("vetra.net y ***", filter.inspect("vetra.net y otro.net").censored());
    }

    @Test void wordsMatchWholeAndIgnoreCaseAccentsSwapsAndStretching() {
        fixture.config.set("filter.words", List.of("pero", "idiot*", "camión", "", "*"));
        for (String text : List.of("PERO", "p3r0", "perooooo", "idiotas", "CAMION", "¡pero!")) {
            assertEquals(ContentFilter.Violation.WORD, filter.inspect(text).violation(), text);
        }
        for (String text : List.of("perro", "esperoso", "camiones", "hola")) {
            assertNull(filter.inspect(text).violation(), text);
        }
        assertEquals("un *** y ***", filter.inspect("un camión y idiotas").censored());
    }

    @Test void disabledFilterAcceptsEverything() {
        fixture.config.set("filter.enabled", false);
        assertNull(filter.inspect("play.example.net").violation());
    }
}
