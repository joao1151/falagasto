package br.com.falagasto.domain;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Understands when something was bought: "ontem", "na sexta", "dia 15", "3 de março", "15/12".
 * Expenses are in the past, so an ambiguous date is always the most recent one.
 */
public final class DateParser {

    private static final List<String> MONTHS = List.of(
            "janeiro", "fevereiro", "marco", "abril", "maio", "junho",
            "julho", "agosto", "setembro", "outubro", "novembro", "dezembro");

    private static final Map<String, DayOfWeek> WEEKDAYS = Map.of(
            "segunda", DayOfWeek.MONDAY, "terca", DayOfWeek.TUESDAY, "quarta", DayOfWeek.WEDNESDAY,
            "quinta", DayOfWeek.THURSDAY, "sexta", DayOfWeek.FRIDAY, "sabado", DayOfWeek.SATURDAY,
            "domingo", DayOfWeek.SUNDAY);

    private static final Pattern NUMERIC = Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}|\\d{2}))?\\b");
    private static final Pattern DAY_AND_MONTH =
            Pattern.compile("\\b(\\d{1,2}) de (" + String.join("|", MONTHS) + ")\\b");
    private static final Pattern DAY = Pattern.compile("\\bdia (\\d{1,2})\\b");
    private static final Pattern WEEKDAY =
            Pattern.compile("\\b(?:n[ao]|essa|esse|ultim[ao]) (segunda|terca|quarta|quinta|sexta|sabado|domingo)\\b");

    static boolean isMonth(String foldedWord) {
        return MONTHS.contains(foldedWord);
    }

    public Optional<LocalDate> parse(String text, LocalDate today) {
        String folded = PortugueseText.fold(text == null ? "" : text);

        if (folded.contains("anteontem") || folded.contains("antes de ontem")) {
            return Optional.of(today.minusDays(2));
        }
        if (Pattern.compile("\\bontem\\b").matcher(folded).find()) {
            return Optional.of(today.minusDays(1));
        }
        if (Pattern.compile("\\bhoje\\b").matcher(folded).find()) {
            return Optional.of(today);
        }
        Matcher m = NUMERIC.matcher(folded);
        if (m.find()) {
            int day = Integer.parseInt(m.group(1));
            int month = Integer.parseInt(m.group(2));
            if (m.group(3) == null) {
                return latest(day, month, today);
            }
            int year = Integer.parseInt(m.group(3));
            return date(year < 100 ? 2000 + year : year, month, day);
        }
        m = DAY_AND_MONTH.matcher(folded);
        if (m.find()) {
            return latest(Integer.parseInt(m.group(1)), MONTHS.indexOf(m.group(2)) + 1, today);
        }
        m = DAY.matcher(folded);
        if (m.find()) {
            return latestDayOfMonth(Integer.parseInt(m.group(1)), today);
        }
        m = WEEKDAY.matcher(folded);
        if (m.find()) {
            return Optional.of(today.with(TemporalAdjusters.previous(WEEKDAYS.get(m.group(1)))));
        }
        return Optional.empty();
    }

    private static Optional<LocalDate> latest(int day, int month, LocalDate today) {
        return date(today.getYear(), month, day)
                .filter(d -> !d.isAfter(today))
                .or(() -> date(today.getYear() - 1, month, day));
    }

    /** "dia 31" said on the 5th of March means the 31st of January: February has none. */
    private static Optional<LocalDate> latestDayOfMonth(int day, LocalDate today) {
        for (int back = 0; back <= 2; back++) {
            LocalDate month = today.minusMonths(back);
            Optional<LocalDate> candidate =
                    date(month.getYear(), month.getMonthValue(), day).filter(d -> !d.isAfter(today));
            if (candidate.isPresent()) {
                return candidate;
            }
        }
        return Optional.empty();
    }

    private static Optional<LocalDate> date(int year, int month, int day) {
        try {
            return Optional.of(LocalDate.of(year, month, day));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }
}
