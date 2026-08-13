package dio.budgeting.application.output;

import dio.budgeting.domain.Category;

import java.math.BigDecimal;

public record CategorySummaryOutput(String category, long transactions, BigDecimal total) {
    public static CategorySummaryOutput of(Category category, long transactions, long totalInCents) {
        return new CategorySummaryOutput(
                category.name(), transactions, TransactionOutput.toDecimalAmount(totalInCents));
    }
}
