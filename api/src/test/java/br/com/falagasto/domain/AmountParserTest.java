package br.com.falagasto.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AmountParserTest {

    private final AmountParser parser = new AmountParser();

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            R$ 1.250,90 no aluguel                       | 1250.90
            gastei 40 reais                              | 40.00
            paguei 40 e 50 no lanche                     | 40.50
            12.50                                        | 12.50
            1,5 mil                                      | 1500.00
            quarenta e dois e cinquenta                  | 42.50
            doze e noventa                               | 12.90
            cento e vinte                                | 120.00
            mil e duzentos                               | 1200.00
            dois mil trezentos e quarenta e cinco reais  | 2345.00
            quarenta reais e cinquenta centavos no uber  | 40.50
            cinquenta centavos                           | 0.50
            comprei um lanche de 30                      | 30.00
            comprei dois cafés por 12 reais              | 12.00
            dia 15 gastei 80                             | 80.00
            às 10h paguei 25                             | 25.00
            3x de 100                                    | 100.00
            15/12 paguei 60                              | 60.00
            3 de março paguei 60                         | 60.00
            """)
    void readsOnePrice(String sentence, BigDecimal expected) {
        assertThat(prices(sentence)).containsExactly(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            quarenta reais e vinte no uber             | 40.00 | 20.00
            30 reais de gasolina e 1.200 de aluguel    | 30.00 | 1200.00
            """)
    void doesNotMergeOrLoseASecondPrice(String sentence, BigDecimal first, BigDecimal second) {
        assertThat(prices(sentence)).containsExactly(first, second);
    }

    @Test
    void findsNothingInSmallTalk() {
        assertThat(prices("oi, tudo bem com você?")).isEmpty();
        assertThat(parser.mentions(null)).isEmpty();
    }

    private Stream<BigDecimal> prices(String sentence) {
        return parser.prices(sentence).stream().map(AmountParser.Mention::value);
    }
}
