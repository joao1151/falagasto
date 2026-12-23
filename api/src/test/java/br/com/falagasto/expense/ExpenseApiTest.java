package br.com.falagasto.expense;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ExpenseApiTest {

    private static final String WALLET = "X-Wallet-Id";

    @Autowired
    private MockMvc mvc;

    private final UUID wallet = UUID.randomUUID();

    @Test
    void summarisesAMonthAndComparesItWithThePreviousOne() throws Exception {
        save(UUID.randomUUID(), "40.10", "GROCERIES", "2026-12-01");
        save(UUID.randomUUID(), "0.20", "GROCERIES", "2026-12-31");
        save(UUID.randomUUID(), "25", "TRANSPORT", "2026-12-10");
        save(UUID.randomUUID(), "10", "OTHER", "2026-11-30");

        mvc.perform(get("/api/expenses/summary").header(WALLET, wallet).param("month", "2026-12"))
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.total").value(65.30))
                .andExpect(jsonPath("$.previousTotal").value(10.00))
                .andExpect(jsonPath("$.categories[0].category").value("GROCERIES"))
                .andExpect(jsonPath("$.categories[0].total").value(40.30));
        mvc.perform(get("/api/expenses").header(WALLET, wallet).param("month", "2026-12"))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].spentOn").value("2026-12-31"));
    }

    @Test
    void savingTheSameIdTwiceKeepsOneExpense() throws Exception {
        UUID id = UUID.randomUUID();
        save(id, "40", "GROCERIES", "2026-12-22").andExpect(status().isCreated());
        save(id, "40", "GROCERIES", "2026-12-22").andExpect(status().isOk());

        mvc.perform(get("/api/expenses").header(WALLET, wallet).param("month", "2026-12"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void walletsCannotSeeOrTouchEachOther() throws Exception {
        UUID id = UUID.randomUUID();
        save(id, "40", "GROCERIES", "2026-12-22");
        UUID stranger = UUID.randomUUID();

        mvc.perform(get("/api/expenses").header(WALLET, stranger).param("month", "2026-12"))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/api/expenses/" + id).header(WALLET, stranger)).andExpect(status().isNotFound());
        mvc.perform(post("/api/expenses").header(WALLET, stranger)
                        .contentType(MediaType.APPLICATION_JSON).content(body(id, "1", "OTHER", "2026-12-22")))
                .andExpect(status().isConflict());
    }

    @Test
    void editsAndDeletes() throws Exception {
        UUID id = UUID.randomUUID();
        save(id, "40", "GROCERIES", "2026-12-22");

        mvc.perform(put("/api/expenses/" + id).header(WALLET, wallet)
                        .contentType(MediaType.APPLICATION_JSON).content(body(id, "45.50", "OTHER", "2026-12-21")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(45.50));
        mvc.perform(delete("/api/expenses/" + id).header(WALLET, wallet)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/expenses/" + id).header(WALLET, wallet)).andExpect(status().isNotFound());
    }

    @Test
    void refusesInvalidExpenses() throws Exception {
        save(UUID.randomUUID(), "0", "OTHER", "2026-12-22")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O valor precisa ser maior que zero."));
        save(UUID.randomUUID(), "10.999", "OTHER", "2026-12-22").andExpect(status().isBadRequest());
        save(UUID.randomUUID(), "10", "PETS", "2026-12-22").andExpect(status().isBadRequest());
        mvc.perform(get("/api/expenses")).andExpect(status().isBadRequest());
    }

    private ResultActions save(UUID id, String amount, String category, String date) throws Exception {
        return mvc.perform(post("/api/expenses").header(WALLET, wallet)
                .contentType(MediaType.APPLICATION_JSON).content(body(id, amount, category, date)));
    }

    private static String body(UUID id, String amount, String category, String date) {
        return """
                {"id": "%s", "amount": %s, "description": "teste", "category": "%s", "spentOn": "%s"}
                """.formatted(id, amount, category, date);
    }
}
