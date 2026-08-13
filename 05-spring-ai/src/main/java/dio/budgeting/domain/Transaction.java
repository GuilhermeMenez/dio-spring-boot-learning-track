package dio.budgeting.domain;

import lombok.Getter;

/**
 * Financial transaction aggregate.
 *
 * <p>{@code amount} is stored as a positive number of cents so money never travels as a
 * floating point value. Conversion to a decimal amount happens at the boundaries.
 */
@Getter
public class Transaction {
    private final TransactionId id;
    private final String description;
    private final long amount;
    private final Category category;

    public Transaction(TransactionId id, String description, long amount, Category category) {
        if (id == null) {
            throw new IllegalArgumentException("transaction id is required");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("transaction description is required");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("transaction amount must be greater than zero");
        }
        if (category == null) {
            throw new IllegalArgumentException("transaction category is required");
        }

        this.id = id;
        this.description = description.strip();
        this.amount = amount;
        this.category = category;
    }

    public Transaction(String description, long amount, Category category) {
        this(new TransactionId(), description, amount, category);
    }
}
