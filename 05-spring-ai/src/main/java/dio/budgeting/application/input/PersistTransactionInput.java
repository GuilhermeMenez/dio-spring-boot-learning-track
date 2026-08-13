package dio.budgeting.application.input;

import dio.budgeting.domain.Category;
import org.springframework.ai.tool.annotation.ToolParam;

public record PersistTransactionInput(
        @ToolParam(description = "Descrição curta do gasto, incluindo o local quando informado")
        String description,

        @ToolParam(description = "Valor do gasto em CENTAVOS (inteiro). Ex.: 80 reais = 8000")
        long amount,

        @ToolParam(description = "Categoria que melhor representa o gasto")
        Category category) {
}
