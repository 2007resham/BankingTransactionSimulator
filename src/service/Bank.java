package service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import exception.AccountNotFoundException;
import exception.InsufficientFundsException;
import exception.InvalidAmountException;
import model.Account;

/**
 * Manages bank accounts, balances, and thread-safe transactions including transfers.
 */
public class Bank {

    // ConcurrentHashMap for thread-safe storage of accounts keyed by account number
    private final ConcurrentHashMap<String, Account> accounts;

    // Counter to auto-generate sequential account numbers starting from ACC1001
    private final AtomicInteger accountCounter;

    public Bank() {
        this.accounts = new ConcurrentHashMap<>();
        this.accountCounter = new AtomicInteger(1001);
    }

    /**
     * Creates a new bank account with an auto-generated account number.
     */
    public Account createAccount(String holderName, double openingBalance) throws InvalidAmountException {
        // Generate account number in format ACC1001, ACC1002, etc.
        String accountNumber = "ACC" + accountCounter.getAndIncrement();

        Account account = new Account(accountNumber, holderName, openingBalance);
        accounts.put(accountNumber, account);
        return account;
    }

    /**
     * Retrieves an account by its account number.
     * Throws AccountNotFoundException if the account does not exist.
     */
    public Account getAccount(String accountNumber) throws AccountNotFoundException {
        Account account = accounts.get(accountNumber);
        if (account == null) {
            throw new AccountNotFoundException("Account not found: " + accountNumber);
        }
        return account;
    }

    /**
     * Deposits the specified amount into the given account.
     */
    public void deposit(String accountNumber, double amount) throws AccountNotFoundException, InvalidAmountException {
        Account account = getAccount(accountNumber);
        account.deposit(amount);
    }

    /**
     * Withdraws the specified amount from the given account.
     */
    public void withdraw(String accountNumber, double amount) throws AccountNotFoundException, InvalidAmountException, InsufficientFundsException {
        Account account = getAccount(accountNumber);
        account.withdraw(amount);
    }

    /**
     * Transfers money from one account to another securely and atomically.
     * Prevents deadlocks by always locking accounts in order of their account numbers.
     */
    public void transfer(String fromAccNo, String toAccNo, double amount) throws AccountNotFoundException, InvalidAmountException, InsufficientFundsException {
        // 1. Validate amount > 0 and fromAccNo != toAccNo BEFORE locking anything
        if (amount <= 0) {
            throw new InvalidAmountException("Transfer amount must be positive: " + amount);
        }
        if (fromAccNo != null && fromAccNo.equals(toAccNo)) {
            throw new InvalidAmountException("Cannot transfer money to the same account: " + fromAccNo);
        }

        // 2. Look up both accounts (throws AccountNotFoundException if missing)
        Account fromAccount = getAccount(fromAccNo);
        Account toAccount = getAccount(toAccNo);

        // 3. Lock BOTH accounts using Account.lock().
        // WHY: Always lock the account with the smaller account number first (compareTo).
        // This prevents circular wait conditions and avoids deadlocks when two threads
        // perform simultaneous opposite transfers (e.g., A->B and B->A).
        Account firstLock;
        Account secondLock;

        if (fromAccNo.compareTo(toAccNo) < 0) {
            firstLock = fromAccount;
            secondLock = toAccount;
        } else {
            firstLock = toAccount;
            secondLock = fromAccount;
        }

        firstLock.lock();
        secondLock.lock();
        try {
            // 4. Perform transfer: withdraw from source, deposit into destination.
            // If transferOut throws InsufficientFundsException, it happens before balance changes,
            // so nothing is changed and no money is lost.
            fromAccount.transferOut(amount, toAccNo);
            toAccount.transferIn(amount, fromAccNo);
        } finally {
            // 5. Unlock both accounts in reverse order (or simply unlock both in finally).
            // ReentrantLock requires unlocking in the reverse order of locking, or ensuring both are unlocked.
            secondLock.unlock();
            firstLock.unlock();
        }
    }

    /**
     * Returns a new ArrayList containing all accounts, sorted by account number.
     */
    public List<Account> getAllAccounts() {
        List<Account> accountList = new ArrayList<>(accounts.values());
        accountList.sort(Comparator.comparing(Account::getAccountNumber));
        return accountList;
    }

    /**
     * Calculates the sum of all current balances across all accounts in the bank.
     */
    public double getTotalMoney() {
        double total = 0.0;
        for (Account account : accounts.values()) {
            total += account.getBalance();
        }
        return total;
    }
}
