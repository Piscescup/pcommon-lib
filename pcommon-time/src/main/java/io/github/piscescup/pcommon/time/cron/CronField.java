package io.github.piscescup.pcommon.time.cron;

import java.util.BitSet;
import java.util.List;

/**
 * Compiles one cron field into its allowed integer values. Numeric terms
 * use ASCII digits and named months and weekdays are case-insensitive.
 *
 * @implNote Weekdays run from zero to six. Seven is an alias for Sunday,
 * retained until after expansion only in explicit ranges.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
enum CronField {
    SECOND(0, 59),
    MINUTE(0, 59),
    HOUR(0, 23),
    MONTH_DAY(1, 31),
    MONTH(1, 12, "JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"),
    WEEK_DAY(0, 6, "SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT");

    private final int minimum;
    private final int maximum;
    private final List<String> names;

    CronField(int minimum, int maximum, String... names) {
        this.minimum = minimum;
        this.maximum = maximum;
        this.names = List.of(names);
    }

    /**
     * Expands a comma-separated field with inclusive ranges and steps.
     *
     * @param field the nonempty field text
     * @return allowed values indexed by their cron number
     * @throws IllegalArgumentException for empty, invalid or descending terms
     */
    BitSet parse(String field) {
        BitSet allowed = new BitSet();
        for (String term : field.split(",", -1)) {
            int slash = term.indexOf('/');
            String span = slash < 0 ? term : term.substring(0, slash);
            int step = slash < 0 ? 1 : number(term.substring(slash + 1), 1, maximum - minimum + 1);
            int first = minimum;
            int last = maximum;
            if (span.equals("*")) {
                if (slash < 0 && field.indexOf(',') >= 0) throw invalid(field);
            } else {
                int dash = span.indexOf('-');
                first = value(dash < 0 ? span : span.substring(0, dash));
                if (dash >= 0) {
                    String end = span.substring(dash + 1);
                    last = value(end);
                    if (this == WEEK_DAY && first > 0 && end.equalsIgnoreCase("SUN")) last = 7;
                    if (first > last) throw invalid(field);
                } else {
                    if (this == WEEK_DAY && first == 7) first = 0;
                    if (slash < 0) last = first;
                }
            }
            for (int i = first; i <= last; i += step) allowed.set(i);
        }
        if (this == WEEK_DAY && allowed.get(7)) {
            allowed.set(0);
            allowed.clear(7);
        }
        return allowed;
    }

    private int value(String token) {
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i).equalsIgnoreCase(token)) return minimum + i;
        }
        return number(token, minimum, this == WEEK_DAY ? 7 : maximum);
    }

    private int number(String token, int min, int max) {
        if (token.isEmpty()) throw invalid(token);
        int result = 0;
        for (int i = 0; i < token.length(); i++) {
            int digit = token.charAt(i) - '0';
            if (digit < 0 || digit > 9) throw invalid(token);
            result = 10 * result + digit;
            if (result > max) throw invalid(token);
        }
        if (result < min) throw invalid(token);
        return result;
    }

    private IllegalArgumentException invalid(String token) {
        return new IllegalArgumentException("Invalid cron " + name() + " field '" + token + "'");
    }
}
