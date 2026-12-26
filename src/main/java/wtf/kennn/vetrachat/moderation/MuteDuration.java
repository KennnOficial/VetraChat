package wtf.kennn.vetrachat.moderation;

import java.util.Locale;
import java.util.regex.Pattern;

public final class MuteDuration {
    private static final Pattern PART = Pattern.compile("([1-9][0-9]*)([smhdw])");

    private MuteDuration() {
    }

    /** Writes the time from one instant to another, such as "1d 2h", or "permanent" when it never expires. */
    public static String format(long expires, long from) {
        if (expires <= 0) return "permanent";
        long seconds = Math.max(1, Math.ceilDiv(expires - from, 1000L));
        long[] amounts = {seconds / 86_400, seconds / 3600 % 24, seconds / 60 % 60, seconds % 60};
        String units = "dhms";
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < amounts.length; index++) {
            if (amounts[index] > 0) text.append(text.isEmpty() ? "" : " ").append(amounts[index]).append(units.charAt(index));
        }
        return text.toString();
    }

    public static long milliseconds(String input) {
        var matcher = PART.matcher(input.toLowerCase(Locale.ROOT));
        long total = 0;
        int end = 0;
        while (matcher.find()) {
            if (matcher.start() != end) throw new IllegalArgumentException("Invalid duration");
            long multiplier = switch (matcher.group(2)) {
                case "s" -> 1000;
                case "m" -> 60_000;
                case "h" -> 3_600_000;
                case "d" -> 86_400_000;
                default -> 604_800_000;
            };
            total = Math.addExact(total, Math.multiplyExact(Long.parseLong(matcher.group(1)), multiplier));
            end = matcher.end();
        }
        if (end != input.length() || total == 0) throw new IllegalArgumentException("Invalid duration");
        return total;
    }
}
