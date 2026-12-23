package br.com.falagasto.draft;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.falagasto.domain.Extraction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

class SpringAiExtractorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private static final String ANSWER = """
            {"transcript": "gastei quarenta no mercado",
             "expenses": [{"amount": 40, "description": "mercado", "category": "GROCERIES", "date": "2026-12-22"}]}
            """;

    private Prompt sent;

    private final ChatModel model = new ChatModel() {
        @Override
        public ChatResponse call(Prompt prompt) {
            sent = prompt;
            return new ChatResponse(List.of(new Generation(new AssistantMessage(ANSWER))));
        }
    };

    private final SpringAiExtractor extractor = new SpringAiExtractor(ChatClient.create(model));

    @Test
    void sendsTheAudioAndReadsTypedExpenses() {
        Extraction extraction = extractor.fromAudio(new AudioClip(new byte[] {1, 2, 3}, "audio/webm"), TODAY);

        assertThat(extraction.transcript()).isEqualTo("gastei quarenta no mercado");
        assertThat(extraction.expenses()).singleElement().satisfies(e -> {
            assertThat(e.amount()).isEqualByComparingTo(new BigDecimal("40"));
            assertThat(e.category()).isEqualTo("GROCERIES");
        });
        assertThat(sent.getUserMessage().getMedia()).singleElement()
                .satisfies(media -> {
                    assertThat(media.getMimeType()).hasToString("audio/webm");
                    assertThat(media.getDataAsByteArray()).containsExactly(1, 2, 3);
                });
    }

    @Test
    void tellsTheModelWhatTodayIsAndWhichCategoriesExist() {
        extractor.fromText("gastei quarenta no mercado", TODAY);

        assertThat(sent.getSystemMessage().getText()).contains("2026-12-22 (Tuesday)", "GROCERIES, RESTAURANTS");
    }

    @Test
    void keepsThePersonsOwnWordsForText() {
        Extraction extraction = extractor.fromText("Gastei 400 {no} mercado", TODAY);

        assertThat(extraction.transcript()).isEqualTo("Gastei 400 {no} mercado");
    }

    @Test
    void doesNotForceTheModelToInventAnAmount() {
        extractor.fromText("comprei pão", TODAY);

        assertThat(sent.getUserMessage().getText())
                .contains("\"required\" : [ \"category\", \"date\", \"description\" ]");
    }
}
