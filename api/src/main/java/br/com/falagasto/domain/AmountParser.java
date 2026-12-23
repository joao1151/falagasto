package br.com.falagasto.domain;

import br.com.falagasto.domain.PortugueseText.Token;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds amounts of money in spoken Brazilian Portuguese, in digits or in words:
 * "R$ 1.250,90", "40 reais", "quarenta e dois e cinquenta", "mil e duzentos".
 *
 * <p>It is used twice: to double-check the amount a language model returned, and to
 * extract expenses without any model at all.
 */
public final class AmountParser {

    /** @param marked true when the text itself says it is money ("reais", "R$", decimals) */
    public record Mention(BigDecimal value, boolean marked, int start, int end) {}

    private static final Map<String, Integer> UNITS = Map.ofEntries(
            Map.entry("um", 1), Map.entry("uma", 1), Map.entry("dois", 2), Map.entry("duas", 2),
            Map.entry("tres", 3), Map.entry("quatro", 4), Map.entry("cinco", 5), Map.entry("seis", 6),
            Map.entry("sete", 7), Map.entry("oito", 8), Map.entry("nove", 9));

    private static final Map<String, Integer> TEENS = Map.ofEntries(
            Map.entry("dez", 10), Map.entry("onze", 11), Map.entry("doze", 12), Map.entry("treze", 13),
            Map.entry("quatorze", 14), Map.entry("catorze", 14), Map.entry("quinze", 15),
            Map.entry("dezesseis", 16), Map.entry("dezessete", 17), Map.entry("dezoito", 18),
            Map.entry("dezenove", 19));

    private static final Map<String, Integer> TENS = Map.of(
            "vinte", 20, "trinta", 30, "quarenta", 40, "cinquenta", 50,
            "sessenta", 60, "setenta", 70, "oitenta", 80, "noventa", 90);

    private static final Map<String, Integer> HUNDREDS = Map.ofEntries(
            Map.entry("cem", 100), Map.entry("cento", 100), Map.entry("duzentos", 200),
            Map.entry("trezentos", 300), Map.entry("quatrocentos", 400), Map.entry("quinhentos", 500),
            Map.entry("seiscentos", 600), Map.entry("setecentos", 700), Map.entry("oitocentos", 800),
            Map.entry("novecentos", 900));

    private static final Set<String> CURRENCY = Set.of("real", "reais", "conto", "contos", "pila", "pilas");
    private static final Set<String> CENTS = Set.of("centavo", "centavos");

    /** A number followed by one of these is a time, a count or a date, not money. */
    private static final Set<String> NOT_MONEY_AFTER = Set.of(
            "h", "hs", "hora", "horas", "min", "minutos", "x", "vez", "vezes", "parcela", "parcelas",
            "dia", "dias", "semana", "semanas", "mes", "meses", "ano", "anos",
            "km", "kg", "g", "ml", "l", "litro", "litros", "quilo", "quilos", "%", "/", ":");

    private record Number(BigDecimal value, int next, boolean decimal, boolean lonelyArticle) {}

    /** Every number that could be money, in order. */
    public List<Mention> mentions(String text) {
        List<Token> tokens = PortugueseText.tokenize(text == null ? "" : text);
        List<Mention> found = new ArrayList<>();
        int i = 0;
        while (i < tokens.size()) {
            boolean symbol = tokens.get(i).value().equals("r$");
            int numberAt = symbol ? i + 1 : i;
            Number number = readNumber(tokens, numberAt);
            if (number == null) {
                i++;
                continue;
            }
            int next = number.next();
            boolean currency = isAny(tokens, next, CURRENCY);
            if (currency) {
                next++;
            }
            boolean money = symbol || currency || number.decimal();
            if (!money && isNotMoney(tokens, numberAt, number)) {
                i = next;
                continue;
            }
            BigDecimal value = number.value();

            if (isAny(tokens, next, CENTS)) { // "cinquenta centavos"
                value = cents(value);
                money = true;
                next++;
            } else if (!number.decimal()) {
                Number after = is(tokens, next, "e") ? readNumber(tokens, next + 1) : null;
                if (after != null && isCents(tokens, after, currency)) {
                    value = value.add(cents(after.value()));
                    money = true;
                    next = isAny(tokens, after.next(), CENTS) ? after.next() + 1 : after.next();
                }
            }
            if (value.signum() > 0) {
                found.add(new Mention(value.setScale(2, RoundingMode.HALF_UP), money,
                        tokens.get(i).start(), tokens.get(next - 1).end()));
            }
            i = next;
        }
        return found;
    }

    /**
     * The mentions most likely to be prices. When the sentence marks some numbers as money, a small
     * bare number is a quantity ("dois cafés por 12 reais"), but a larger one is still a price
     * ("30 reais de gasolina e 1.200 de aluguel"): losing an expense silently is the worse mistake.
     */
    public List<Mention> prices(String text) {
        List<Mention> all = mentions(text);
        if (all.stream().noneMatch(Mention::marked)) {
            return all;
        }
        return all.stream().filter(m -> m.marked() || m.value().compareTo(BigDecimal.TEN) >= 0).toList();
    }

    /** True when this exact amount was said in the text. */
    public boolean isMentioned(BigDecimal amount, String text) {
        return mentions(text).stream().anyMatch(m -> m.value().compareTo(amount) == 0);
    }

    /**
     * "doze e noventa" is R$ 12,90 and "quarenta reais e cinquenta" is R$ 40,50.
     * "quarenta reais e vinte no uber" is two expenses, so a following preposition stops it.
     */
    private static boolean isCents(List<Token> tokens, Number after, boolean afterCurrency) {
        if (after.decimal() || after.value().compareTo(BigDecimal.valueOf(100)) >= 0) {
            return false;
        }
        if (isAny(tokens, after.next(), CENTS)) {
            return true;
        }
        if (isAny(tokens, after.next(), CURRENCY)) {
            return false;
        }
        boolean twoDigits = after.value().compareTo(BigDecimal.TEN) >= 0;
        boolean anotherExpense = afterCurrency
                && isAny(tokens, after.next(), Set.of("no", "na", "nos", "nas", "de", "do", "da", "com", "em", "pro", "pra"));
        return twoDigits && !anotherExpense;
    }

    private static boolean isNotMoney(List<Token> tokens, int at, Number number) {
        if (number.lonelyArticle()) {
            return true; // "um lanche" is an article, not R$ 1,00
        }
        if (isAny(tokens, number.next(), NOT_MONEY_AFTER)) {
            return true;
        }
        if (is(tokens, number.next(), "de") && number.next() + 1 < tokens.size()
                && DateParser.isMonth(tokens.get(number.next() + 1).value())) {
            return true;
        }
        return at > 0 && isAny(tokens, at - 1, Set.of("dia", "/", ":"));
    }

    private static Number readNumber(List<Token> tokens, int i) {
        if (i >= tokens.size()) {
            return null;
        }
        if (tokens.get(i).isNumeric()) {
            BigDecimal value = parseDigits(tokens.get(i).value());
            boolean decimal = value.scale() > 0;
            if (is(tokens, i + 1, "mil")) {
                return new Number(value.multiply(BigDecimal.valueOf(1000)), i + 2, false, false);
            }
            return new Number(value, i + 1, decimal, false);
        }
        return readWords(tokens, i);
    }

    /** Reads "dois mil trezentos e quarenta e cinco" from the largest magnitude to the smallest. */
    private static Number readWords(List<Token> tokens, int start) {
        int[] below = readBelowThousand(tokens, start);
        int total;
        int next;
        if (is(tokens, start, "mil")) {
            total = 1000;
            next = start + 1;
        } else if (below == null) {
            return null;
        } else if (is(tokens, below[1], "mil")) {
            total = below[0] * 1000;
            next = below[1] + 1;
        } else {
            String word = tokens.get(start).value();
            boolean article = below[1] == start + 1 && (word.equals("um") || word.equals("uma"));
            return new Number(BigDecimal.valueOf(below[0]), below[1], false, article);
        }
        int restAt = is(tokens, next, "e") ? next + 1 : next;
        int[] rest = readBelowThousand(tokens, restAt);
        if (rest != null) {
            total += rest[0];
            next = rest[1];
        }
        return new Number(BigDecimal.valueOf(total), next, false, false);
    }

    /** Returns {value, next token index}, or null when there is no number word here. */
    private static int[] readBelowThousand(List<Token> tokens, int start) {
        int total = 0;
        int i = start;
        boolean matched = false;
        for (Map<String, Integer> magnitude : List.of(HUNDREDS, TENS, TEENS, UNITS)) {
            if (matched && magnitude == TEENS && total % 100 != 0) {
                continue; // "vinte e doze" is not a number
            }
            int at = matched ? i + 1 : i;
            if (matched && !is(tokens, i, "e")) {
                break;
            }
            Integer value = at < tokens.size() ? magnitude.get(tokens.get(at).value()) : null;
            if (value == null) {
                continue;
            }
            total += value;
            i = at + 1;
            matched = true;
            if (magnitude == TEENS) {
                break;
            }
        }
        return matched ? new int[] {total, i} : null;
    }

    /** "1.250,90" and "1250.90" are both 1250.90; "1.250" is 1250. */
    private static BigDecimal parseDigits(String digits) {
        String value = digits;
        if (value.contains(",")) {
            value = value.replace(".", "").replaceFirst(",(?=\\d{1,2}$)", ".").replace(",", "");
        } else if (value.matches("\\d{1,3}(\\.\\d{3})+")) {
            value = value.replace(".", "");
        } else if (!value.matches("\\d+(\\.\\d{1,2})?")) {
            value = value.replace(".", "");
        }
        return new BigDecimal(value);
    }

    private static BigDecimal cents(BigDecimal value) {
        return value.movePointLeft(2);
    }

    private static boolean is(List<Token> tokens, int i, String value) {
        return i < tokens.size() && tokens.get(i).value().equals(value);
    }

    private static boolean isAny(List<Token> tokens, int i, Set<String> values) {
        return i >= 0 && i < tokens.size() && values.contains(tokens.get(i).value());
    }
}
