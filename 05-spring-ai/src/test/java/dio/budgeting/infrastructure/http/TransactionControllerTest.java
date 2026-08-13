package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeSpendingUseCase;
import dio.budgeting.application.output.CategorySummaryOutput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PersistTransactionUseCase persistTransactionUseCase;

    @MockitoBean
    ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase;

    @MockitoBean
    SummarizeSpendingUseCase summarizeSpendingUseCase;

    @Test
    void should_createTransaction_when_bodyIsValid() throws Exception {
        given(persistTransactionUseCase.execute(any()))
                .willReturn(new TransactionOutput("id-1", "mercado", "GROCERIES", new BigDecimal("80.00")));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"mercado","category":"GROCERIES","amount":8000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(80.00))
                .andExpect(jsonPath("$.category").value("GROCERIES"));
    }

    @Test
    void should_listTransactionsByCategory() throws Exception {
        given(listTransactionsByCategoryUseCase.execute(Category.PHARMA))
                .willReturn(List.of(new TransactionOutput("id-2", "farmácia", "PHARMA", new BigDecimal("40.00"))));

        mockMvc.perform(get("/transactions/PHARMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].description").value("farmácia"));
    }

    /** Guards the literal-vs-template mapping: /summary must not be parsed as a Category. */
    @Test
    void should_resolveSummary_ratherThanTreatingItAsACategory() throws Exception {
        given(summarizeSpendingUseCase.execute())
                .willReturn(List.of(new CategorySummaryOutput("GROCERIES", 2, new BigDecimal("120.00"))));

        mockMvc.perform(get("/transactions/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("GROCERIES"))
                .andExpect(jsonPath("$[0].transactions").value(2))
                .andExpect(jsonPath("$[0].total").value(120.00));
    }

    @Test
    void should_returnBadRequest_when_categoryIsUnknown() throws Exception {
        mockMvc.perform(get("/transactions/CRYPTO"))
                .andExpect(status().isBadRequest());
    }
}
