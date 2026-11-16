package service;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import exception.InvalidAmountException;
import model.Account;

/**
 * Demonstrates the necessity of thread safety by comparing unsafe (no locks)
 * operations vs. thread-safe (locked) operations.
 */
public class RaceConditionDemo {

    // FOR DEMONSTRATION ONLY. Deliberately NOT thread-safe, to show what goes wrong without locks.
    private static class UnsafeAccount {
        private String accountNumber;
        private long balance;

        public UnsafeAccount(String accountNumber, long balance) {
            this.accountNumber = accountNumber;
            this.balance = balance;
        }

        public void deposit(long amount) {
            // Unsafe: read-modify-write cycle is not atomic
            balance = balance + amount;
        }

        public void withdraw(long amount) {
            // Unsafe: read-modify-write cycle is not atomic
            balance = balance - amount;
        }

        public long getBalance() {
            return balance;
        }
    }

    public void run() {
        System.out.println("\n========================================================================");
        System.out.println("                SCENARIO A: LOST UPDATES ON ONE ACCOUNT                 ");
        System.out.println("========================================================================");
        runScenarioA();

        System.out.println("\n========================================================================");
        System.out.println("               SCENARIO B: TRANSFERS BETWEEN TWO ACCOUNTS               ");
        System.out.println("========================================================================");
        runScenarioB();

        System.out.println("\n--- SUMMARY ---");
        System.out.println("1. Unsafe version fails because threads read the same balance value simultaneously.");
        System.out.println("2. Both threads calculate their update based on that stale value, writing back wrong results.");
        System.out.println("3. Locks fix this by ensuring only one thread can modify an account's state at a time.");
    }

    private void runScenarioA() {
        int threads = 8;
        int increments = 50000;
        long expected = (long) threads * increments;

        System.out.println("\n--- UNSAFE EXECUTION (No Locks) ---");
        UnsafeAccount unsafeAcc = new UnsafeAccount("U1", 0);
        executeTasks(threads, () -> {
            for (int i = 0; i < increments; i++) unsafeAcc.deposit(1);
        });
        System.out.println(String.format("Expected Balance: Rs. %,d", expected));
        System.out.println(String.format("Actual Balance  : Rs. %,d", unsafeAcc.getBalance()));
        System.out.println(String.format("Rupees Lost     : Rs. %,d", (expected - unsafeAcc.getBalance())));
        System.out.println("================================");
        System.out.println("UNSAFE RESULT: " + (expected == unsafeAcc.getBalance() ? "PASSED" : "FAILED (lost updates)"));
        System.out.println("================================");

        System.out.println("\n--- SAFE EXECUTION (With Locks) ---");
        Bank bank = new Bank();
        Account safeAcc = null;
        try {
            safeAcc = bank.createAccount("S1", 0);
        } catch (InvalidAmountException e) { e.printStackTrace(); }
        final Account finalSafeAcc = safeAcc;
        executeTasks(threads, () -> {
            for (int i = 0; i < increments; i++) {
                try { bank.deposit(finalSafeAcc.getAccountNumber(), 1); } catch (Exception e) {}
            }
        });
        System.out.println(String.format("Expected Balance: Rs. %,d", expected));
        System.out.println(String.format("Actual Balance  : Rs. %,d", (long)safeAcc.getBalance()));
        System.out.println("================================");
        System.out.println("SAFE RESULT: " + (expected == (long)safeAcc.getBalance() ? "PASSED" : "FAILED"));
        System.out.println("================================");
    }

    private void runScenarioB() {
        int threads = 8;
        int transfers = 20000;
        long initial = 100000;
        long expectedTotal = initial * 2;

        System.out.println("\n--- UNSAFE EXECUTION (No Locks) ---");
        UnsafeAccount unsafeA = new UnsafeAccount("UA", initial);
        UnsafeAccount unsafeB = new UnsafeAccount("UB", initial);
        executeTasks(threads, () -> {
            for (int i = 0; i < transfers; i++) {
                unsafeA.withdraw(1);
                unsafeB.deposit(1);
            }
        });
        long actual = unsafeA.getBalance() + unsafeB.getBalance();
        System.out.println(String.format("Expected Total: Rs. %,d", expectedTotal));
        System.out.println(String.format("Actual Total  : Rs. %,d", actual));
        System.out.println("================================");
        System.out.println("UNSAFE RESULT: " + (expectedTotal == actual ? "PASSED" : "FAILED"));
        System.out.println("================================");

        System.out.println("\n--- SAFE EXECUTION (With Locks) ---");
        Bank bank = new Bank();
        Account safeA = null;
        Account safeB = null;
        try {
            safeA = bank.createAccount("SA", initial);
            safeB = bank.createAccount("SB", initial);
        } catch (Exception e) { e.printStackTrace(); }
        final Account finalA = safeA;
        final Account finalB = safeB;
        executeTasks(threads, () -> {
            for (int i = 0; i < transfers; i++) {
                try { bank.transfer(finalA.getAccountNumber(), finalB.getAccountNumber(), 1); } catch (Exception e) {}
            }
        });
        long actualSafe = (long)safeA.getBalance() + (long)safeB.getBalance();
        System.out.println(String.format("Expected Total: Rs. %,d", expectedTotal));
        System.out.println(String.format("Actual Total  : Rs. %,d", actualSafe));
        System.out.println("================================");
        System.out.println("SAFE RESULT: " + (expectedTotal == actualSafe ? "PASSED" : "FAILED"));
        System.out.println("================================");
    }

    private void executeTasks(int threadCount, Runnable task) {
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        for (int i = 0; i < threadCount; i++) {
            executor.submit(task);
        }
        executor.shutdown();
        try {
            executor.awaitTermination(1, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
