package wtf.kennn.vetrachat.moderation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MuteDurationTest {
    @Test void supportsCompoundDurationsAndRejectsGarbageAndOverflow() {
        assertEquals(5_400_000, MuteDuration.milliseconds("1h30m"));
        assertEquals(604_800_000, MuteDuration.milliseconds("1w"));
        for (String value : new String[]{"0s", "-2m", "1hxyz", "garbage", "1", "", "1.5h"}) {
            assertThrows(IllegalArgumentException.class, () -> MuteDuration.milliseconds(value));
        }
        assertThrows(ArithmeticException.class, () -> MuteDuration.milliseconds("9223372036854775807w"));
    }

    @Test void formatsRemainingTime() {
        assertEquals("permanent", MuteDuration.format(0, 5_000));
        assertEquals("1d 2h", MuteDuration.format(93_600_000, 0));
        assertEquals("1m 1s", MuteDuration.format(60_001, 0));
        assertEquals("1s", MuteDuration.format(1, 5_000));
    }
}
