package wtf.kennn.vetrachat.game;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import org.bukkit.plugin.java.JavaPlugin;
import wtf.kennn.vetrachat.language.Languages;

/** Builds questions from the configuration. */
public final class RoundFactory {
    /** The first answer is the one shown to players. */
    public record Round(GameType type, String prompt, List<String> answers) {
        public boolean accepts(String text) {
            String given = normalize(text);
            return !given.isEmpty() && answers.stream().anyMatch(answer -> normalize(answer).equals(given));
        }
    }

    private final JavaPlugin plugin;
    private final Random random;

    public RoundFactory(JavaPlugin plugin, Random random) {
        this.plugin = plugin;
        this.random = random;
    }

    /** Returns null if the game has nothing valid configured. */
    public Round create(GameType type, String previousPrompt) {
        if (type == GameType.MATH) return math();
        List<String> entries = entries(type);
        if (entries.isEmpty()) return null;
        Round round = null;
        // A few attempts are enough to avoid asking the same thing twice in a row.
        for (int attempt = 0; attempt < 5; attempt++) {
            round = fromEntry(type, entries.get(random.nextInt(entries.size())), entries);
            if (!round.prompt().equals(previousPrompt)) break;
        }
        return round;
    }

    public List<String> entries(GameType type) {
        return plugin.getConfig().getStringList(entriesPath(type, Languages.defaultCode(plugin))).stream()
                .map(String::strip).filter(entry -> problem(type, entry) == null).toList();
    }

    public static String entriesPath(GameType type, String language) {
        return type.path() + ".entries." + language;
    }

    /** Returns the menu text that explains why an entry cannot be used, or null if it is valid. */
    public static String problem(GameType type, String entry) {
        if (type == GameType.TRIVIA) {
            int split = entry.lastIndexOf('=');
            boolean valid = split > 0 && !entry.substring(0, split).isBlank() && !answers(entry).isEmpty();
            return valid ? null : "error-trivia";
        }
        if (type == GameType.TYPING) return normalize(entry).isEmpty() ? "error-text" : null;
        return entry.chars().filter(Character::isLetterOrDigit).count() < 2 ? "error-word" : null;
    }

    private static List<String> answers(String entry) {
        return Arrays.stream(entry.substring(entry.lastIndexOf('=') + 1).split(";"))
                .map(String::strip).filter(answer -> !normalize(answer).isEmpty()).toList();
    }

    private Round fromEntry(GameType type, String entry, List<String> entries) {
        return switch (type) {
            case TRIVIA -> new Round(type, entry.substring(0, entry.lastIndexOf('=')).strip(), answers(entry));
            case UNSCRAMBLE -> new Round(type, scramble(entry), withAlternatives(entry, entries.stream()
                    .filter(other -> letters(other).equals(letters(entry))).toList()));
            case COMPLETE -> complete(entry, entries);
            default -> new Round(type, entry, List.of(entry));
        };
    }

    private List<String> withAlternatives(String answer, List<String> alternatives) {
        List<String> answers = new ArrayList<>(List.of(answer));
        answers.addAll(alternatives);
        return answers.stream().distinct().toList();
    }

    private String letters(String text) {
        char[] letters = normalize(text).toCharArray();
        Arrays.sort(letters);
        return new String(letters);
    }

    private String scramble(String entry) {
        List<String> words = new ArrayList<>();
        for (String word : entry.toLowerCase(Locale.ROOT).split("\\s+")) {
            List<String> letters = new ArrayList<>(Arrays.asList(word.split("")));
            for (int attempt = 0; attempt < 10; attempt++) {
                Collections.shuffle(letters, random);
                if (!String.join("", letters).equals(word)) break;
            }
            words.add(String.join("", letters));
        }
        return String.join(" ", words);
    }

    private Round complete(String entry, List<String> entries) {
        List<Integer> positions = new ArrayList<>();
        for (int index = 0; index < entry.length(); index++) {
            if (Character.isLetterOrDigit(entry.charAt(index))) positions.add(index);
        }
        Collections.shuffle(positions, random);
        int percent = Math.clamp(plugin.getConfig().getInt(GameType.COMPLETE.path() + ".hidden-percent", 50), 1, 99);
        int count = Math.clamp(Math.round(positions.size() * percent / 100.0), 1, positions.size() - 1);
        List<Integer> hidden = positions.subList(0, count);
        List<String> shown = new ArrayList<>();
        for (int index = 0; index < entry.length(); index++) {
            shown.add(hidden.contains(index) ? "_" : String.valueOf(entry.charAt(index)));
        }
        return new Round(GameType.COMPLETE, String.join(" ", shown), withAlternatives(entry, entries.stream()
                .filter(other -> fits(other, entry, hidden)).toList()));
    }

    /** True if another configured word also fits the visible letters. */
    private boolean fits(String other, String entry, List<Integer> hidden) {
        if (other.length() != entry.length()) return false;
        for (int index = 0; index < entry.length(); index++) {
            if (!hidden.contains(index) && Character.toLowerCase(other.charAt(index)) != Character.toLowerCase(entry.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    private Round math() {
        var config = plugin.getConfig();
        List<String> operations = config.getStringList(GameType.MATH.path() + ".operations").stream()
                .map(String::strip).filter(List.of("+", "-", "*")::contains).toList();
        String operation = operations.isEmpty() ? "+" : operations.get(random.nextInt(operations.size()));
        String limit = operation.equals("*") ? ".max-factor" : ".max-number";
        int maximum = Math.clamp(config.getInt(GameType.MATH.path() + limit, 12), 1, 10_000);
        int first = random.nextInt(maximum) + 1;
        int second = random.nextInt(maximum) + 1;
        if (operation.equals("-") && second > first) {
            int swap = first;
            first = second;
            second = swap;
        }
        int result = switch (operation) {
            case "*" -> first * second;
            case "-" -> first - second;
            default -> first + second;
        };
        return new Round(GameType.MATH, first + " " + operation.replace("*", "x") + " " + second, List.of(String.valueOf(result)));
    }

    /** Ignores case, accents, extra spaces and the punctuation around an answer. */
    static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replaceAll("\\s+", " ")
                .replaceAll("^[ ¿¡\"']+|[ .,!?\"']+$", "");
    }
}
