package dio.budgeting.application.output;

import dio.budgeting.domain.Transaction;

import java.math.BigDecimal;

public record TransactionOutput(String id, String description, String category, BigDecimal amount) {
    public static TransactionOutput from(Transaction transaction) {
        return new TransactionOutput(
                transaction.getId().uuid().toString(),
                transaction.getDescription(),
                transaction.getCategory().name(),
                toDecimalAmount(transaction.getAmount()));
    }

    /** Cents are the storage unit; the boundary exposes the amount in reais. */
    static BigDecimal toDecimalAmount(long cents) {
        return BigDecimal.valueOf(cents).movePointLeft(2);
    }
}
