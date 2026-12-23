package br.com.falagasto.draft;

import br.com.falagasto.domain.Category;
import br.com.falagasto.domain.ExtractedExpense;
import br.com.falagasto.domain.Extraction;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.util.MimeType;

/**
 * Asks a multimodal model for typed output. The audio goes straight to the model, so transcription
 * and extraction are one call: half the latency and cost of speech-to-text followed by a chat call.
 */
public class SpringAiExtractor implements AiExtractor {

    private static final Resource SYSTEM_PROMPT = new ClassPathResource("prompts/extract-expenses.st");

    private static final String CATEGORIES =
            Arrays.stream(Category.values()).map(Enum::name).collect(Collectors.joining(", "));

    /** The schema sent to the model follows this order, so it writes the transcript before reading prices off it. */
    @JsonPropertyOrder({"transcript", "expenses"})
    record ModelAnswer(String transcript, List<ModelExpense> expenses) {}

    /** The amount is nullable on purpose: a required number would push the model to make one up. */
    record ModelExpense(@Nullable BigDecimal amount, String description, String category, String date) {}

    private final ChatClient chat;

    public SpringAiExtractor(ChatClient chat) {
        this.chat = chat;
    }

    @Override
    public Extraction fromText(String text, LocalDate today) {
        ModelAnswer answer = prompt(today)
                .user(u -> u.text("Sentence:\n{sentence}").param("sentence", text))
                .call()
                .entity(ModelAnswer.class);
        // Keep the person's own words: the model must not get to rewrite what it is checked against.
        return extraction(text, answer);
    }

    @Override
    public Extraction fromAudio(AudioClip clip, LocalDate today) {
        ModelAnswer answer = prompt(today)
                .user(u -> u.text("The sentence is in the attached audio.")
                        .media(MimeType.valueOf(clip.mediaType()), new ByteArrayResource(clip.bytes())))
                .call()
                .entity(ModelAnswer.class);
        return extraction(answer == null ? "" : answer.transcript(), answer);
    }

    private ChatClient.ChatClientRequestSpec prompt(LocalDate today) {
        return chat.prompt().system(s -> s.text(SYSTEM_PROMPT)
                .param("today", today.toString())
                .param("weekday", today.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                .param("categories", CATEGORIES));
    }

    private static Extraction extraction(String transcript, ModelAnswer answer) {
        List<ExtractedExpense> expenses = answer == null || answer.expenses() == null
                ? List.of()
                : answer.expenses().stream()
                        .map(e -> new ExtractedExpense(e.amount(), e.description(), e.category(), e.date()))
                        .toList();
        return new Extraction(transcript, expenses, Extraction.Engine.AI);
    }
}
