package br.com.falagasto.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Keyword categories, used when no language model is available. The first category that matches wins. */
public final class CategoryMatcher {

    private static final Map<Category, Pattern> KEYWORDS = new LinkedHashMap<>();

    static {
        put(Category.HEALTH, "farmacia", "remedios?", "medic[oa]", "consulta", "dentista", "exames?", "academia", "plano de saude");
        put(Category.EDUCATION, "curso", "livros?", "faculdade", "escola", "mensalidade", "aula", "papelaria");
        put(Category.HOUSING, "aluguel", "condominio", "luz", "agua", "internet", "gas", "iptu", "conta de energia");
        put(Category.TRANSPORT, "uber", "taxi", "99", "onibus", "metro", "gasolina", "combustivel", "posto",
                "estacionamento", "pedagio", "passagem", "corrida");
        put(Category.GROCERIES, "mercado", "supermercado", "mercadinho", "feira", "hortifruti", "padaria", "acougue", "compras do mes");
        put(Category.RESTAURANTS, "restaurante", "almoco", "jantar", "lanche", "pizza", "hamburguer", "ifood", "cafe",
                "cafes", "acaraje", "bar", "lanchonete", "sorvete", "acai");
        put(Category.LEISURE, "cinema", "show", "teatro", "netflix", "spotify", "streaming", "viagem", "hotel", "jogo", "festa", "praia");
        put(Category.SHOPPING, "roupas?", "sapato", "tenis", "camisa", "presente", "celular", "shopping", "amazon", "shopee", "loja");
    }

    private static void put(Category category, String... words) {
        KEYWORDS.put(category, Pattern.compile("\\b(?:" + String.join("|", List.of(words)) + ")\\b"));
    }

    public Optional<Category> match(String text) {
        String folded = PortugueseText.fold(text);
        return KEYWORDS.entrySet().stream()
                .filter(e -> e.getValue().matcher(folded).find())
                .map(Map.Entry::getKey)
                .findFirst();
    }
}
