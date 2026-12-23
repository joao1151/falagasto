package br.com.falagasto.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DateParserTest {

    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 22);

    private final DateParser parser = new DateParser();

    @ParameterizedTest
    @CsvSource({
        "hoje, 2026-12-22",
        "ontem, 2026-12-21",
        "anteontem, 2026-12-20",
        "antes de ontem, 2026-12-20",
        "na sexta, 2026-12-18",
        "na terça, 2026-12-15",
        "dia 15, 2026-12-15",
        "dia 30, 2026-11-30",
        "3 de março, 2026-03-03",
        "28/12, 2025-12-28",
        "05/01/26, 2026-01-05",
    })
    void picksTheMostRecentPastDate(String text, LocalDate expected) {
        assertThat(parser.parse(text, TUESDAY)).contains(expected);
    }

    @Test
    void skipsMonthsThatDoNotHaveTheDay() {
        assertThat(parser.parse("dia 31", LocalDate.of(2026, 3, 5))).contains(LocalDate.of(2026, 1, 31));
    }

    @Test
    void ignoresImpossibleDates() {
        assertThat(parser.parse("45/13", TUESDAY)).isEmpty();
        assertThat(parser.parse("gastei 40 no mercado", TUESDAY)).isEmpty();
    }
}
