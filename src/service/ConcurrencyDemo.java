package service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import exception.AccountNotFoundException;
import exception.InsufficientFundsException;
import exception.InvalidAmountException;
import model.Account;
import model.Transaction;
import model.TransactionType;

/**
 * Demonstrates thread-safe banking operations using a dedicated bank instance.
 */
public class ConcurrencyDemo {

    public void run() {
        // Create an isolated Bank instance so demo tasks do not affect user-created accounts
        Bank bank = new Bank();
        List<Account> accounts = new ArrayList<>();

        try {
            accounts.add(bank.createAccount("Alice", 10000));
            accounts.add(bank.createAccount("Bob", 20000));
            accounts.add(bank.createAccount("Charlie", 15000));
            accounts.add(bank.createAccount("David", 5000));
        } catch (InvalidAmountException e) {
            e.printStackTrace();
        }

        double startingTotal = bank.getTotalMoney();
        printTable("BEFORE", accounts, startingTotal);

        // WHY: Fixed thread pool (8 threads) simulates concurrent multi-user activity efficiently without creating 200 individual threads.
        ExecutorService executor = Executors.newFixedThreadPool(8);

        // WHY: AtomicLong is used because counters are updated concurrently by multiple worker threads.
        AtomicLong totalDeposited = new AtomicLong(0);
        AtomicLong totalWithdrawn = new AtomicLong(0);
        AtomicInteger successfulTasks = new AtomicInteger(0);
        AtomicInteger failedTasks = new AtomicInteger(0);

        for (int i = 0; i < 200; i++) {
            executor.submit(() -> {
                int op = ThreadLocalRandom.current().nextInt(3);
                int acc1Idx = ThreadLocalRandom.current().nextInt(4);
                Account acc1 = accounts.get(acc1Idx);
                // Use whole-rupee amounts to prevent floating point precision errors during verification
                int amount = ThreadLocalRandom.current().nextInt(100, 2001);

                try {
                    switch (op) {
                        case 0: // Deposit
                            bank.deposit(acc1.getAccountNumber(), amount);
                            // Add to totalDeposited ONLY after bank call succeeds
                            totalDeposited.addAndGet(amount);
                            System.out.println(Thread.currentThread().getName() + " | DEPOSIT | Rs. " + amount + " | Acc: " + acc1.getAccountNumber() + " | OK");
                            break;
                        case 1: // Withdraw
                            bank.withdraw(acc1.getAccountNumber(), amount);
                            // Add to totalWithdrawn ONLY after bank call succeeds
                            totalWithdrawn.addAndGet(amount);
                            System.out.println(Thread.currentThread().getName() + " | WITHDRAW | Rs. " + amount + " | Acc: " + acc1.getAccountNumber() + " | OK");
                            break;
                        case 2: // Transfer
                            int acc2Idx = ThreadLocalRandom.current().nextInt(4);
                            while (acc2Idx == acc1Idx) acc2Idx = ThreadLocalRandom.current().nextInt(4);
                            Account acc2 = accounts.get(acc2Idx);
                            bank.transfer(acc1.getAccountNumber(), acc2.getAccountNumber(), amount);
                            System.out.println(Thread.currentThread().getName() + " | TRANSFER | Rs. " + amount + " | " + acc1.getAccountNumber() + "->" + acc2.getAccountNumber() + " | OK");
                            break;
                    }
                    successfulTasks.incrementAndGet();
                } catch (InsufficientFundsException e) {
                    // WHY: Failed withdrawals/transfers due to insufficient funds are expected conditions, not bugs.
                    // Money was NOT modified, so totalWithdrawn/totalDeposited should not be updated.
                    failedTasks.incrementAndGet();
                    System.out.println(Thread.currentThread().getName() + " | FAILED (Insufficient Funds)");
                } catch (Exception e) {
                    System.out.println(Thread.currentThread().getName() + " | ERROR: " + e.getMessage());
                }
            });
        }

        // WHY: shutdown() stops accepting new tasks, awaitTermination waits until all 200 tasks finish
        // so that the AFTER table and consistency checks calculate the final stable balances.
        executor.shutdown();
        try {
            if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
                System.out.println("Timeout waiting for tasks to finish.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        double endingTotal = bank.getTotalMoney();
        printTable("AFTER", accounts, endingTotal);

        System.out.println("\n--- CONSISTENCY CHECKS ---");
        double expectedTotal = startingTotal + totalDeposited.get() - totalWithdrawn.get();
        System.out.println("Starting Total: Rs. " + startingTotal);
        System.out.println("Total Deposits: Rs. " + totalDeposited.get());
        System.out.println("Total Withdraws: Rs. " + totalWithdrawn.get());
        System.out.println("Expected Total: Rs. " + expectedTotal);
        System.out.println("Actual Total  : Rs. " + endingTotal);
        System.out.println("CONSISTENCY CHECK 1: " + (Math.abs(expectedTotal - endingTotal) < 0.01 ? "PASSED" : "FAILED"));

        boolean allAccountsPassed = true;
        for (Account acc : accounts) {
            double sumHistory = acc.getOpeningBalance();
            for (Transaction tx : acc.getHistory()) {
                if (tx.getType() == TransactionType.DEPOSIT || tx.getType() == TransactionType.TRANSFER_IN) {
                    sumHistory += tx.getAmount();
                } else {
                    sumHistory -= tx.getAmount();
                }
            }
            boolean passed = Math.abs(sumHistory - acc.getBalance()) < 0.01;
            if (!passed) allAccountsPassed = false;
            System.out.println("Account " + acc.getAccountNumber() + ": " + (passed ? "PASSED" : "FAILED") +
                               " | Txns: " + acc.getHistory().size());
        }
        System.out.println("CONSISTENCY CHECK 2: " + (allAccountsPassed ? "PASSED" : "FAILED"));
        System.out.println("Successful Tasks: " + successfulTasks.get() + " | Failed Tasks: " + failedTasks.get());
    }

    private void printTable(String stage, List<Account> accounts, double total) {
        System.out.println("\n--- " + stage + " TABLE ---");
        System.out.printf("%-15s | %-15s | %-15s%n", "Account No.", "Holder", "Balance");
        for (Account a : accounts) {
            System.out.printf("%-15s | %-15s | Rs. %.2f%n", a.getAccountNumber(), a.getHolderName(), a.getBalance());
        }
        System.out.println("Total Bank Balance: Rs. " + total);
    }
}
