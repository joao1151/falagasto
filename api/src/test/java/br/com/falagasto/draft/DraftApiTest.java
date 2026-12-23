package br.com.falagasto.draft;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.falagasto.domain.ExtractedExpense;
import br.com.falagasto.domain.Extraction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class DraftApiTest {

    private static final MockMultipartFile RECORDING =
            new MockMultipartFile("audio", "gasto.webm", "audio/webm;codecs=opus", new byte[] {1, 2, 3});

    @Nested
    @SpringBootTest(properties = "app.drafts-per-minute=1000")
    @AutoConfigureMockMvc
    class WithoutAModel {

        @Autowired
        private MockMvc mvc;

        @Test
        void textStillWorks() throws Exception {
            mvc.perform(text("gastei 40 no mercado e 25 no uber"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.engine").value("RULES"))
                    .andExpect(jsonPath("$.highlights[1].start").value(23))
                    .andExpect(jsonPath("$.highlights[1].end").value(25))
                    .andExpect(jsonPath("$.drafts.length()").value(2))
                    .andExpect(jsonPath("$.drafts[1].amount").value(25.00))
                    .andExpect(jsonPath("$.drafts[1].category").value("TRANSPORT"));
        }

        @Test
        void audioIsAnnouncedAsOffAndRefusedClearly() throws Exception {
            mvc.perform(get("/api/drafts/capabilities")).andExpect(jsonPath("$.audio").value(false));
            mvc.perform(multipart("/api/drafts/audio").file(RECORDING))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.detail").value(containsString("Escreva o gasto")));
        }

        @Test
        void refusesEmptyText() throws Exception {
            mvc.perform(text("  "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Escreva o que você gastou."));
        }
    }

    @Nested
    @SpringBootTest(properties = "app.drafts-per-minute=1000")
    @AutoConfigureMockMvc
    class WithAModel {

        @Autowired
        private MockMvc mvc;

        @MockitoBean
        private AiExtractor model;

        @Test
        void anAmountTheModelInventedReachesThePersonFlagged() throws Exception {
            given(model.fromAudio(any(), any())).willReturn(new Extraction(
                    "gastei quarenta no mercado",
                    List.of(new ExtractedExpense(new BigDecimal("400"), "mercado", "GROCERIES", LocalDate.now().toString())),
                    Extraction.Engine.AI));

            mvc.perform(multipart("/api/drafts/audio").file(RECORDING))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.transcript").value("gastei quarenta no mercado"))
                    .andExpect(jsonPath("$.drafts[0].issues[0]").value("AMOUNT_NOT_IN_TRANSCRIPT"));
        }

        @Test
        void textFallsBackToRulesWhenTheModelFails() throws Exception {
            given(model.fromText(any(), any())).willThrow(new IllegalStateException("429 quota exceeded"));

            mvc.perform(text("gastei 40 no mercado"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.engine").value("RULES"))
                    .andExpect(jsonPath("$.drafts[0].amount").value(40.00));
        }

        @Test
        void audioFailureDoesNotLeakTheProviderError() throws Exception {
            given(model.fromAudio(any(), any())).willThrow(new IllegalStateException("key=secret"));

            mvc.perform(multipart("/api/drafts/audio").file(RECORDING))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.detail").value("Não consegui ouvir agora. Tente de novo ou escreva o gasto."));
        }

        @Test
        void refusesFilesThatAreNotAudio() throws Exception {
            var pdf = new MockMultipartFile("audio", "a.pdf", "application/pdf", new byte[] {1});
            mvc.perform(multipart("/api/drafts/audio").file(pdf)).andExpect(status().isUnsupportedMediaType());
        }
    }

    @Nested
    @SpringBootTest(properties = "app.drafts-per-minute=2")
    @AutoConfigureMockMvc
    class RateLimit {

        @Autowired
        private MockMvc mvc;

        @Test
        void stopsABurstFromOneAddress() throws Exception {
            int refused = 0;
            for (int i = 0; i < 6; i++) { // 6 requests cannot fit in two windows of 2
                if (mvc.perform(text("gastei 40")).andReturn().getResponse().getStatus() == 429) {
                    refused++;
                }
            }
            assertThat(refused).isPositive();
        }
    }

    private static MockHttpServletRequestBuilder text(String sentence) {
        return post("/api/drafts/text")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"" + sentence + "\"}");
    }
}
