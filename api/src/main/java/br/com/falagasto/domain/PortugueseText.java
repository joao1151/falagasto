package br.com.falagasto.domain;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shared text handling for the Portuguese parsers. */
final class PortugueseText {

    private static final Pattern TOKEN = Pattern.compile("r\\$|\\d[\\d.,]*\\d|\\d|[a-z]+|[^\\sa-z0-9]");

    private PortugueseText() {}

    record Token(String value, int start, int end) {
        boolean isNumeric() {
            return Character.isDigit(value.charAt(0));
        }
    }

    /** One char per accented letter. Positions found in a folded text are only valid in this form. */
    static String compose(String text) {
        return text == null ? "" : Normalizer.normalize(text, Normalizer.Form.NFC).strip();
    }

    /** Lower case without accents, keeping one output char per input char so positions still match. */
    static String fold(String composed) {
        StringBuilder folded = new StringBuilder(composed.length());
        for (int i = 0; i < composed.length(); i++) {
            String decomposed = Normalizer.normalize(String.valueOf(composed.charAt(i)), Normalizer.Form.NFD);
            folded.append(Character.toLowerCase(decomposed.charAt(0)));
        }
        return folded.toString();
    }

    static List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(fold(text));
        while (matcher.find()) {
            tokens.add(new Token(matcher.group(), matcher.start(), matcher.end()));
        }
        return tokens;
    }
}
