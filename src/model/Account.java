package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import exception.InsufficientFundsException;
import exception.InvalidAmountException;

/**
 * Represents a bank account with transaction history and thread-safe operations.
 */
public class Account {

    private final String accountNumber;
    private final String holderName;
    private final double openingBalance;
    private double balance;
    private final List<Transaction> history;
    private final ReentrantLock lock;

    public Account(String accountNumber, String holderName, double openingBalance) throws InvalidAmountException {
        // Validate opening balance is not negative
        if (openingBalance < 0) {
            throw new InvalidAmountException("Opening balance cannot be negative: " + openingBalance);
        }

        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.openingBalance = openingBalance;
        this.balance = openingBalance;
        this.history = new ArrayList<>();
        this.lock = new ReentrantLock();
    }

    /**
     * Deposits the specified amount into this account.
     * Thread-safe: uses this account's lock to prevent concurrent modifications.
     */
    public void deposit(double amount) throws InvalidAmountException {
        // Validate amount is positive
        if (amount <= 0) {
            throw new InvalidAmountException("Deposit amount must be positive: " + amount);
        }

        lock.lock();
        try {
            // Update balance and record transaction
            balance += amount;
            Transaction transaction = new Transaction(
                accountNumber,
                TransactionType.DEPOSIT,
                amount,
                balance,
                "Deposit of " + amount
            );
            history.add(transaction);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Withdraws the specified amount from this account.
     * Thread-safe: uses this account's lock to prevent concurrent modifications.
     */
    public void withdraw(double amount) throws InvalidAmountException, InsufficientFundsException {
        // Validate amount is positive
        if (amount <= 0) {
            throw new InvalidAmountException("Withdrawal amount must be positive: " + amount);
        }

        // Check if sufficient funds exist
        if (amount > balance) {
            throw new InsufficientFundsException("Insufficient funds. Available: " + balance + ", Requested: " + amount);
        }

        lock.lock();
        try {
            // Update balance and record transaction
            balance -= amount;
            Transaction transaction = new Transaction(
                accountNumber,
                TransactionType.WITHDRAWAL,
                amount,
                balance,
                "Withdrawal of " + amount
            );
            history.add(transaction);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Records an incoming transfer from another account.
     * Thread-safe: uses this account's lock to prevent concurrent modifications.
     */
    public void transferIn(double amount, String fromAccountNumber) throws InvalidAmountException {
        // Validate amount is positive
        if (amount <= 0) {
            throw new InvalidAmountException("Transfer amount must be positive: " + amount);
        }

        lock.lock();
        try {
            // Update balance and record transaction
            balance += amount;
            Transaction transaction = new Transaction(
                accountNumber,
                TransactionType.TRANSFER_IN,
                amount,
                balance,
                "Transfer from " + fromAccountNumber
            );
            history.add(transaction);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Transfers the specified amount to another account.
     * Thread-safe: uses this account's lock to prevent concurrent modifications.
     */
    public void transferOut(double amount, String toAccountNumber) throws InvalidAmountException, InsufficientFundsException {
        // Validate amount is positive
        if (amount <= 0) {
            throw new InvalidAmountException("Transfer amount must be positive: " + amount);
        }

        // Check if sufficient funds exist
        if (amount > balance) {
            throw new InsufficientFundsException("Insufficient funds. Available: " + balance + ", Requested: " + amount);
        }

        lock.lock();
        try {
            // Update balance and record transaction
            balance -= amount;
            Transaction transaction = new Transaction(
                accountNumber,
                TransactionType.TRANSFER_OUT,
                amount,
                balance,
                "Transfer to " + toAccountNumber
            );
            history.add(transaction);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the current balance.
     * Thread-safe: returns a snapshot of the current balance.
     */
    public double getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns a copy of the transaction history.
     * Thread-safe: returns a new ArrayList to prevent external modification.
     */
    public List<Transaction> getHistory() {
        lock.lock();
        try {
            return new ArrayList<>(history);
        } finally {
            lock.unlock();
        }
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public double getOpeningBalance() {
        return openingBalance;
    }

    /**
     * Exposes the account's lock for coordinated operations between accounts.
     * This allows Bank class to lock two accounts together for atomic transfers.
     */
    public ReentrantLock getLock() {
        return lock;
    }

    /**
     * Locks this account.
     * Exposed for coordinated operations with other accounts.
     */
    public void lock() {
        lock.lock();
    }

    /**
     * Unlocks this account.
     * Exposed for coordinated operations with other accounts.
     */
    public void unlock() {
        lock.unlock();
    }
}
