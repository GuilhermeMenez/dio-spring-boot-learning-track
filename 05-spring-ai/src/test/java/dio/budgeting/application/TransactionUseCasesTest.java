package dio.budgeting.application;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Covers the use cases the model reaches through tool calling, backed by an in-memory repository.
 */
class TransactionUseCasesTest {
    private InMemoryTransactionRepository repository;
    private PersistTransactionUseCase persist;
    private ListTransactionsByCategoryUseCase listByCategory;
    private SummarizeSpendingUseCase summarize;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
        persist = new PersistTransactionUseCase(repository);
        listByCategory = new ListTransactionsByCategoryUseCase(repository);
        summarize = new SummarizeSpendingUseCase(repository);
    }

    @Test
    void should_reportAmountInReais_when_transactionIsPersistedInCents() {
        var output = persist.execute(new PersistTransactionInput("mercado", 8000, Category.GROCERIES));

        assertThat(output.amount()).isEqualByComparingTo("80.00");
        assertThat(output.category()).isEqualTo("GROCERIES");
        assertThat(output.description()).isEqualTo("mercado");
        assertThat(output.id()).isNotBlank();
    }

    @Test
    void should_convertOddCentAmounts() {
        var output = persist.execute(new PersistTransactionInput("padaria", 199, Category.GROCERIES));

        assertThat(output.amount()).isEqualByComparingTo("1.99");
    }

    @Test
    void should_rejectNonPositiveAmounts() {
        var input = new PersistTransactionInput("mercado", 0, Category.GROCERIES);

        assertThatThrownBy(() -> persist.execute(input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void should_listOnlyTheRequestedCategory() {
        persist.execute(new PersistTransactionInput("mercado", 8000, Category.GROCERIES));
        persist.execute(new PersistTransactionInput("farmácia", 4000, Category.PHARMA));

        var groceries = listByCategory.execute(Category.GROCERIES);

        assertThat(groceries).singleElement()
                .satisfies(output -> assertThat(output.description()).isEqualTo("mercado"));
    }

    @Test
    void should_totalSpendingPerCategory_sortedByHighestTotal() {
        persist.execute(new PersistTransactionInput("mercado", 8000, Category.GROCERIES));
        persist.execute(new PersistTransactionInput("feira", 4000, Category.GROCERIES));
        persist.execute(new PersistTransactionInput("farmácia", 9000, Category.PHARMA));

        var summary = summarize.execute();

        assertThat(summary).hasSize(2);
        assertThat(summary.getFirst().category()).isEqualTo("GROCERIES");
        assertThat(summary.getFirst().total()).isEqualByComparingTo("120.00");
        assertThat(summary.getFirst().transactions()).isEqualTo(2);
        assertThat(summary.getLast().total()).isEqualByComparingTo(BigDecimal.valueOf(90));
    }

    @Test
    void should_returnEmptySummary_when_thereAreNoTransactions() {
        assertThat(summarize.execute()).isEmpty();
    }

    private static class InMemoryTransactionRepository implements TransactionRepository {
        private final List<Transaction> transactions = new ArrayList<>();

        @Override
        public Transaction save(Transaction transaction) {
            transactions.add(transaction);
            return transaction;
        }

        @Override
        public List<Transaction> findAll() {
            return List.copyOf(transactions);
        }

        @Override
        public List<Transaction> findAllByCategory(Category category) {
            return transactions.stream().filter(it -> it.getCategory() == category).toList();
        }
    }
}
