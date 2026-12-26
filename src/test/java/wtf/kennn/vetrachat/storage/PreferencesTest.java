package wtf.kennn.vetrachat.storage;

import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wtf.kennn.vetrachat.PluginFixture;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class PreferencesTest {
    @TempDir Path directory;

    @Test void preservesPreferencesReasonsAndExpiryAcrossRestart() {
        var fixture = new PluginFixture();
        when(fixture.plugin.getDataFolder()).thenReturn(directory.toFile());
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        var state = new PlayerState(fixture.plugin);
        state.load();
        state.toggleMentions(alice);
        state.togglePrivate(alice);
        state.channel(alice, "staff");
        state.muteUntil(alice, System.currentTimeMillis() + 86_400_000, "Spam");
        state.muteUntil(bob, 1, "Expired");
        state.save();
        var restored = new PlayerState(fixture.plugin);
        restored.load();
        assertTrue(restored.isMuted(alice));
        assertEquals("Spam", restored.muteReason(alice));
        assertTrue(restored.expireMutes().contains(bob));
        assertFalse(restored.isMuted(bob));
        assertTrue(restored.privateDisabled(alice));
        assertTrue(restored.mentionsDisabled(alice));
        assertEquals("staff", restored.channel(alice));
        restored.setMuted(alice, false);
        assertFalse(restored.isMuted(alice));
        assertEquals(0, restored.muteExpires(alice));
        assertFalse(restored.togglePrivate(alice));
        restored.save();
        restored.load();
        assertFalse(restored.privateDisabled(alice));
        assertFalse(restored.isMuted(alice));
    }
}
