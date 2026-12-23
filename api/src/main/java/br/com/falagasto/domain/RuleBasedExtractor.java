package br.com.falagasto.domain;

import br.com.falagasto.domain.AmountParser.Mention;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts expenses from text with rules only. It keeps the app usable without an API key,
 * when the model's quota runs out, and in tests.
 */
public final class RuleBasedExtractor {

    private static final Pattern CONNECTOR = Pattern.compile("\\s+e\\s+(?:mais\\s+)?|\\s*[,;]\\s*(?:e\\s+)?");

    /** Words that carry no information about what was bought. */
    private static final Pattern FILLER = Pattern.compile(
            "(?iu)\\b(eu|gastei|paguei|comprei|foi|foram|deu|custou|por|hoje|ontem|anteontem|antes de ontem"
                    + "|dia \\d{1,2}|\\d{1,2} de \\p{L}+|\\d{1,2}/\\d{1,2}(/\\d{2,4})?"
                    + "|(?:na|no|essa|esse|última|último) (?:segunda|terça|quarta|quinta|sexta|sábado|domingo)(?:-feira| feira)?(?: passad[ao])?)\\b");

    private static final Pattern EDGE_WORDS =
            Pattern.compile("(?iu)^(?:(?:no|na|nos|nas|de|do|da|em|com|e|um|uma|o|a|pro|pra)\\s+)+|(?:\\s+(?:no|na|de|do|da|em|com|e|o|a))+$");

    private final AmountParser amounts;
    private final DateParser dates;
    private final CategoryMatcher categories;

    public RuleBasedExtractor(AmountParser amounts, DateParser dates, CategoryMatcher categories) {
        this.amounts = amounts;
        this.dates = dates;
        this.categories = categories;
    }

    public Extraction extract(String sentence, LocalDate today) {
        String text = PortugueseText.compose(sentence);
        List<Mention> prices = amounts.prices(text);
        // A date said once ("ontem gastei 40 no mercado e 25 no uber") applies to every expense.
        String sharedDate = dates.parse(text, today).orElse(today).toString();

        List<ExtractedExpense> expenses = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < prices.size(); i++) {
            Mention price = prices.get(i);
            int end = i + 1 < prices.size() ? boundary(text, price.end(), prices.get(i + 1).start()) : text.length();
            String clause = text.substring(start, price.start()) + " " + text.substring(price.end(), end);
            String date = dates.parse(clause, today).map(LocalDate::toString).orElse(sharedDate);
            expenses.add(new ExtractedExpense(
                    price.value(),
                    describe(clause),
                    categories.match(clause).map(Category::name).orElse(null),
                    date));
            start = end;
        }
        return new Extraction(text, expenses, Extraction.Engine.RULES);
    }

    /** Where one expense ends and the next begins: the last "e" or comma between the two prices. */
    private static int boundary(String text, int from, int to) {
        Matcher matcher = CONNECTOR.matcher(text).region(from, to);
        int cut = to;
        while (matcher.find()) {
            cut = matcher.start();
        }
        return cut;
    }

    private static String describe(String clause) {
        String text = FILLER.matcher(clause).replaceAll(" ");
        text = text.replaceAll("[.,;!?]+", " ").replaceAll("\\s+", " ").strip();
        text = EDGE_WORDS.matcher(text).replaceAll("").strip();
        return text;
    }
}
