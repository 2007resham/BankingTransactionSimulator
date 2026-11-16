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
        System.out.println("\n--- SCENARIO A: Lost Updates on One Account ---");
        runScenarioA();

        System.out.println("\n--- SCENARIO B: Transfers Between Two Accounts ---");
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

        // UNSAFE
        UnsafeAccount unsafeAcc = new UnsafeAccount("U1", 0);
        executeTasks(threads, () -> {
            for (int i = 0; i < increments; i++) unsafeAcc.deposit(1);
        });
        System.out.println("UNSAFE (One Acc): Expected=" + expected + ", Actual=" + unsafeAcc.getBalance() +
                           ", Lost=" + (expected - unsafeAcc.getBalance()) +
                           " -> " + (expected == unsafeAcc.getBalance() ? "PASSED" : "FAILED (lost updates)"));

        // SAFE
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
        System.out.println("SAFE (One Acc): Expected=" + expected + ", Actual=" + (long)safeAcc.getBalance() +
                           " -> " + (expected == (long)safeAcc.getBalance() ? "PASSED" : "FAILED"));
    }

    private void runScenarioB() {
        int threads = 8;
        int transfers = 20000;
        long initial = 100000;

        // UNSAFE
        UnsafeAccount unsafeA = new UnsafeAccount("UA", initial);
        UnsafeAccount unsafeB = new UnsafeAccount("UB", initial);
        executeTasks(threads, () -> {
            for (int i = 0; i < transfers; i++) {
                unsafeA.withdraw(1);
                unsafeB.deposit(1);
            }
        });
        long actual = unsafeA.getBalance() + unsafeB.getBalance();
        System.out.println("UNSAFE (Transfer): Expected Total=" + (initial * 2) + ", Actual Total=" + actual +
                           " -> " + ((initial * 2) == actual ? "PASSED" : "FAILED"));

        // SAFE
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
        System.out.println("SAFE (Transfer): Expected Total=" + (initial * 2) + ", Actual Total=" + actualSafe +
                           " -> " + ((initial * 2) == actualSafe ? "PASSED" : "FAILED"));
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
