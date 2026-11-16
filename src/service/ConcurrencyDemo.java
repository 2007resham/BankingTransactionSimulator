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
        printTable("--- BEFORE ---", accounts, startingTotal);

        System.out.println("\n--- DURING: Running 200 Concurrent Tasks ---");
        ExecutorService executor = Executors.newFixedThreadPool(8);

        AtomicLong totalDeposited = new AtomicLong(0);
        AtomicLong totalWithdrawn = new AtomicLong(0);
        AtomicInteger successfulTasks = new AtomicInteger(0);
        AtomicInteger failedTasks = new AtomicInteger(0);

        for (int i = 0; i < 200; i++) {
            executor.submit(() -> {
                int op = ThreadLocalRandom.current().nextInt(3);
                int acc1Idx = ThreadLocalRandom.current().nextInt(4);
                Account acc1 = accounts.get(acc1Idx);
                int amount = ThreadLocalRandom.current().nextInt(100, 2001);

                try {
                    switch (op) {
                        case 0: // Deposit
                            bank.deposit(acc1.getAccountNumber(), amount);
                            totalDeposited.addAndGet(amount);
                            System.out.println(Thread.currentThread().getName() + " | DEPOSIT  | Rs. " + amount + " | Acc: " + acc1.getAccountNumber() + " | OK");
                            break;
                        case 1: // Withdraw
                            bank.withdraw(acc1.getAccountNumber(), amount);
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
                    failedTasks.incrementAndGet();
                    System.out.println(Thread.currentThread().getName() + " | FAILED (Insufficient Funds)");
                } catch (Exception e) {
                    System.out.println(Thread.currentThread().getName() + " | ERROR: " + e.getMessage());
                }
            });
        }

        executor.shutdown();
        try {
            if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
                System.out.println("Timeout waiting for tasks to finish.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        double endingTotal = bank.getTotalMoney();
        printTable("--- AFTER ---", accounts, endingTotal);

        System.out.println("\n--- CONSISTENCY CHECK ---");
        double expectedTotal = startingTotal + totalDeposited.get() - totalWithdrawn.get();
        System.out.println(String.format("Starting Total : Rs. %,.2f", startingTotal));
        System.out.println(String.format("Total Deposits : Rs. %,d", totalDeposited.get()));
        System.out.println(String.format("Total Withdraws: Rs. %,d", totalWithdrawn.get()));
        System.out.println(String.format("Expected Total : Rs. %,.2f", expectedTotal));
        System.out.println(String.format("Actual Total   : Rs. %,.2f", endingTotal));

        boolean check1 = Math.abs(expectedTotal - endingTotal) < 0.01;
        System.out.println("================================");
        System.out.println("CONSISTENCY CHECK 1: " + (check1 ? "PASSED" : "FAILED"));
        System.out.println("================================");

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
            System.out.println(String.format("Account %s: %s | Txns: %d", acc.getAccountNumber(), (passed ? "PASSED" : "FAILED"), acc.getHistory().size()));
        }
        System.out.println("================================");
        System.out.println("CONSISTENCY CHECK 2: " + (allAccountsPassed ? "PASSED" : "FAILED"));
        System.out.println("================================");
        System.out.println("Summary: Successful Tasks: " + successfulTasks.get() + " | Failed Tasks: " + failedTasks.get());
    }

    private void printTable(String title, List<Account> accounts, double total) {
        System.out.println("\n" + title);
        System.out.println("------------------------------------------------------------------------");
        System.out.printf("%-15s | %-15s | %-20s%n", "Account No.", "Holder", "Balance");
        System.out.println("------------------------------------------------------------------------");
        for (Account a : accounts) {
            System.out.printf("%-15s | %-15s | Rs. %,15.2f%n", a.getAccountNumber(), a.getHolderName(), a.getBalance());
        }
        System.out.println("------------------------------------------------------------------------");
        System.out.println(String.format("Total Bank Balance: Rs. %,.2f", total));
        System.out.println("------------------------------------------------------------------------");
    }
}
