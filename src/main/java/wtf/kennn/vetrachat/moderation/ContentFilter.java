package wtf.kennn.vetrachat.moderation;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.plugin.java.JavaPlugin;

public final class ContentFilter {
    private static final Pattern IP = Pattern.compile(
            "(?<![0-9.])(?:(?:25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])\\.){3}(?:25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])(?::[0-9]{1,5})?(?![0-9])");
    private static final Pattern LINK = Pattern.compile(
            "(https?://|www\\.)?((?:[a-z0-9-]+\\.)+[a-z]{2,24})(?![\\p{L}\\p{N}])(?::[0-9]{1,5})?(?:/\\S*)?",
            Pattern.CASE_INSENSITIVE);

    public enum Violation { WORD, ADVERTISING }

    /** The first violation found, or null, and the text with every violation replaced. */
    public record Result(Violation violation, String censored) {
    }

    private final JavaPlugin plugin;

    public ContentFilter(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Result inspect(String text) {
        var config = plugin.getConfig();
        if (!config.getBoolean("filter.enabled")) return new Result(null, text);
        boolean[] hidden = new boolean[text.length()];
        Violation violation = null;
        if (config.getBoolean("filter.advertising.block-ips") && hide(IP.matcher(text), hidden)) {
            violation = Violation.ADVERTISING;
        }
        if (config.getBoolean("filter.advertising.block-links") && hideLinks(text, hidden)) {
            violation = Violation.ADVERTISING;
        }
        String folded = fold(text);
        for (String word : config.getStringList("filter.words")) {
            Pattern pattern = wordPattern(word);
            if (pattern != null && hide(pattern.matcher(folded), hidden) && violation == null) {
                violation = Violation.WORD;
            }
        }
        return new Result(violation, violation == null ? text : censor(text, hidden));
    }

    private boolean hide(Matcher matcher, boolean[] hidden) {
        boolean found = false;
        while (matcher.find()) {
            java.util.Arrays.fill(hidden, matcher.start(), matcher.end(), true);
            found = true;
        }
        return found;
    }

    private boolean hideLinks(String text, boolean[] hidden) {
        List<String> endings = lower(plugin.getConfig().getStringList("filter.advertising.endings"));
        List<String> allowed = lower(plugin.getConfig().getStringList("filter.advertising.allowed-domains"));
        boolean found = false;
        Matcher matcher = LINK.matcher(text);
        while (matcher.find()) {
            String host = matcher.group(2).toLowerCase(Locale.ROOT);
            // Without http:// or www., "hola.que" is a typo rather than a link unless its ending is a known one.
            boolean link = matcher.group(1) != null
                    || List.of(host.split("\\.")).stream().skip(1).anyMatch(endings::contains);
            if (!link || allowed.stream().anyMatch(domain -> host.equals(domain) || host.endsWith("." + domain))) continue;
            java.util.Arrays.fill(hidden, matcher.start(), matcher.end(), true);
            found = true;
        }
        return found;
    }

    private List<String> lower(List<String> values) {
        return values.stream().map(value -> value.strip().toLowerCase(Locale.ROOT)).filter(value -> !value.isEmpty()).toList();
    }

    private String censor(String text, boolean[] hidden) {
        String replacement = plugin.getConfig().getString("filter.replacement", "***");
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < text.length(); index++) {
            if (!hidden[index]) result.append(text.charAt(index));
            else if (index == 0 || !hidden[index - 1]) result.append(replacement);
        }
        return result.toString();
    }

    /** Matches whole words. "*" stands for any letters; stretched letters ("baaad") still match. */
    private Pattern wordPattern(String word) {
        String folded = fold(word.strip());
        if (folded.replace("*", "").isBlank()) return null;
        StringBuilder expression = new StringBuilder("(?<![\\p{L}\\p{N}])");
        for (char letter : folded.toCharArray()) {
            if (letter == '*') {
                expression.append("[\\p{L}\\p{N}]*");
            } else {
                String quoted = Pattern.quote(String.valueOf(letter));
                // Doubled letters are left alone because they change the word in Spanish: pero / perro.
                expression.append(quoted).append("(?:").append(quoted).append("{2,})?");
            }
        }
        return Pattern.compile(expression.append("(?![\\p{L}\\p{N}])").toString());
    }

    /** Lowercases and removes accents and common number swaps without changing the length. */
    private String fold(String text) {
        StringBuilder result = new StringBuilder(text.length());
        for (char letter : text.toCharArray()) {
            char base = Character.isSurrogate(letter) ? letter
                    : Normalizer.normalize(String.valueOf(letter), Normalizer.Form.NFD).charAt(0);
            result.append(switch (Character.toLowerCase(base)) {
                case '0' -> 'o';
                case '1' -> 'i';
                case '3' -> 'e';
                case '4', '@' -> 'a';
                case '5', '$' -> 's';
                case '7' -> 't';
                default -> Character.toLowerCase(base);
            });
        }
        return result.toString();
    }
}
