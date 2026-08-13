package dio.budgeting.application;

import dio.budgeting.application.output.CategorySummaryOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Answers "how much did I spend" style questions by aggregating spending per category.
 */
@Service
public class SummarizeSpendingUseCase {
    private final TransactionRepository transactionRepository;

    public SummarizeSpendingUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Tool(name = "summarize-spending",
            description = "Resume o total gasto e a quantidade de transações em cada categoria")
    public List<CategorySummaryOutput> execute() {
        Map<Category, List<Transaction>> byCategory = transactionRepository.findAll()
                .stream()
                .collect(Collectors.groupingBy(Transaction::getCategory));

        return byCategory.entrySet()
                .stream()
                .map(entry -> CategorySummaryOutput.of(
                        entry.getKey(),
                        entry.getValue().size(),
                        entry.getValue().stream().mapToLong(Transaction::getAmount).sum()))
                .sorted(Comparator.comparing(CategorySummaryOutput::total).reversed())
                .toList();
    }
}
