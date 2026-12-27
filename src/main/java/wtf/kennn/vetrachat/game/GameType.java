package wtf.kennn.vetrachat.game;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public enum GameType {
    TRIVIA, UNSCRAMBLE, COMPLETE, MATH, TYPING;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String path() {
        return "games.types." + id();
    }

    /** Math questions are generated; every other game picks from its configured entries. */
    public boolean usesEntries() {
        return this != MATH;
    }

    public static Optional<GameType> find(String id) {
        return Arrays.stream(values()).filter(type -> type.id().equalsIgnoreCase(id)).findFirst();
    }

    public static List<String> ids() {
        return Arrays.stream(values()).map(GameType::id).toList();
    }
}
