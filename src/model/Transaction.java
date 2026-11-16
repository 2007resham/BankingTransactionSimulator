package model;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Immutable class representing a single banking transaction.
 */
public class Transaction {

    // Static counter to auto-generate unique transaction IDs across instances
    private static final AtomicInteger counter = new AtomicInteger(1);

    private final int id;
    private final String accountNumber;
    private final TransactionType type;
    private final double amount;
    private final double balanceAfter;
    private final LocalDateTime timestamp;
    private final String description;

    public Transaction(String accountNumber, TransactionType type, double amount, double balanceAfter, String description) {
        this.id = counter.getAndIncrement();
        this.accountNumber = accountNumber;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.timestamp = LocalDateTime.now();
        this.description = description;
    }

    public int getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public TransactionType getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return "Transaction [ID=" + id +
               ", Account=" + accountNumber +
               ", Type=" + type +
               ", Amount=" + amount +
               ", BalanceAfter=" + balanceAfter +
               ", Time=" + timestamp +
               ", Description=" + description + "]";
    }
}
