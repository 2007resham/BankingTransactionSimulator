import java.util.List;
import java.util.Scanner;

import exception.AccountNotFoundException;
import exception.InsufficientFundsException;
import exception.InvalidAmountException;
import model.Account;
import service.Bank;
import util.StatementGenerator;

/**
 * Main console application entry point for the Banking Transaction Simulator.
 */
public class Main {

    private static final Bank bank = new Bank();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        printBanner();

        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            System.out.println("------------------------------------------------------------------------");
            switch (choice) {
                case "1":
                    handleCreateAccount();
                    break;
                case "2":
                    handleDeposit();
                    break;
                case "3":
                    handleWithdraw();
                    break;
                case "4":
                    handleTransfer();
                    break;
                case "5":
                    handleViewAllAccounts();
                    break;
                case "6":
                    handleAccountStatement();
                    break;
                case "7":
                    handleConcurrencyDemo();
                    break;
                case "8":
                    System.out.println("Thank you for using Java National Bank Simulator. Goodbye!");
                    running = false;
                    break;
                default:
                    System.out.println("[Error] Invalid option. Please enter a number between 1 and 8.");
            }
            System.out.println("------------------------------------------------------------------------\n");
        }

        scanner.close();
    }

    private static void printBanner() {
        System.out.println("========================================================================");
        System.out.println("                 JAVA NATIONAL BANK TRANSACTION SIMULATOR               ");
        System.out.println("                 College Project Evaluation Console App                 ");
        System.out.println("========================================================================");
    }

    private static void printMenu() {
        System.out.println("\n--- MAIN MENU ---");
        System.out.println("1. Create Account");
        System.out.println("2. Deposit Money");
        System.out.println("3. Withdraw Money");
        System.out.println("4. Transfer Money");
        System.out.println("5. View All Account Balances");
        System.out.println("6. Print Account Statement");
        System.out.println("7. Run Multithreading Demo (Phase 4 Placeholder)");
        System.out.println("8. Exit");
        System.out.print("Enter your choice (1-8): ");
    }

    private static void handleCreateAccount() {
        System.out.println("\n[Create Account]");
        System.out.print("Enter account holder name: ");
        String holderName = scanner.nextLine().trim();

        if (holderName.isEmpty()) {
            System.out.println("[Error] Holder name cannot be empty.");
            return;
        }

        double openingBalance = readPositiveDouble("Enter opening balance (Rs.): ");
        if (openingBalance < 0) {
            return;
        }

        try {
            Account account = bank.createAccount(holderName, openingBalance);
            System.out.println("[Success] Account created successfully!");
            System.out.println("Account Number : " + account.getAccountNumber());
            System.out.println("Holder Name    : " + account.getHolderName());
            System.out.println("Opening Balance: Rs. " + String.format("%.2f", account.getBalance()));
        } catch (InvalidAmountException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private static void handleDeposit() {
        System.out.println("\n[Deposit Money]");
        System.out.print("Enter account number: ");
        String accNo = scanner.nextLine().trim();

        try {
            Account account = bank.getAccount(accNo);
            double balanceBefore = account.getBalance();
            System.out.println("Holder Name: " + account.getHolderName() + " | Current Balance: Rs. " + String.format("%.2f", balanceBefore));

            double amount = readPositiveDouble("Enter amount to deposit (Rs.): ");
            if (amount <= 0) return;

            bank.deposit(accNo, amount);
            double balanceAfter = account.getBalance();

            System.out.println("[Success] Deposit completed successfully.");
            System.out.println("Balance Before: Rs. " + String.format("%.2f", balanceBefore));
            System.out.println("Deposit Amount: Rs. " + String.format("%.2f", amount));
            System.out.println("Balance After : Rs. " + String.format("%.2f", balanceAfter));

        } catch (AccountNotFoundException | InvalidAmountException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private static void handleWithdraw() {
        System.out.println("\n[Withdraw Money]");
        System.out.print("Enter account number: ");
        String accNo = scanner.nextLine().trim();

        try {
            Account account = bank.getAccount(accNo);
            double balanceBefore = account.getBalance();
            System.out.println("Holder Name: " + account.getHolderName() + " | Current Balance: Rs. " + String.format("%.2f", balanceBefore));

            double amount = readPositiveDouble("Enter amount to withdraw (Rs.): ");
            if (amount <= 0) return;

            bank.withdraw(accNo, amount);
            double balanceAfter = account.getBalance();

            System.out.println("[Success] Withdrawal completed successfully.");
            System.out.println("Balance Before: Rs. " + String.format("%.2f", balanceBefore));
            System.out.println("Withdrawal Amt: Rs. " + String.format("%.2f", amount));
            System.out.println("Balance After : Rs. " + String.format("%.2f", balanceAfter));

        } catch (AccountNotFoundException | InvalidAmountException | InsufficientFundsException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private static void handleTransfer() {
        System.out.println("\n[Transfer Money]");
        System.out.print("Enter source account number: ");
        String fromAccNo = scanner.nextLine().trim();

        System.out.print("Enter destination account number: ");
        String toAccNo = scanner.nextLine().trim();

        try {
            Account fromAccount = bank.getAccount(fromAccNo);
            Account toAccount = bank.getAccount(toAccNo);

            double fromBefore = fromAccount.getBalance();
            double toBefore = toAccount.getBalance();

            System.out.println("Source Account (" + fromAccNo + ") Balance: Rs. " + String.format("%.2f", fromBefore));
            System.out.println("Destination Account (" + toAccNo + ") Balance: Rs. " + String.format("%.2f", toBefore));

            double amount = readPositiveDouble("Enter amount to transfer (Rs.): ");
            if (amount <= 0) return;

            bank.transfer(fromAccNo, toAccNo, amount);

            double fromAfter = fromAccount.getBalance();
            double toAfter = toAccount.getBalance();

            System.out.println("[Success] Transfer completed successfully.");
            System.out.println("Source Account (" + fromAccNo + ")     - Before: Rs. " + String.format("%.2f", fromBefore) + " | After: Rs. " + String.format("%.2f", fromAfter));
            System.out.println("Destination Account (" + toAccNo + ") - Before: Rs. " + String.format("%.2f", toBefore) + " | After: Rs. " + String.format("%.2f", toAfter));

        } catch (AccountNotFoundException | InvalidAmountException | InsufficientFundsException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private static void handleViewAllAccounts() {
        System.out.println("\n[All Account Balances]");
        List<Account> accounts = bank.getAllAccounts();

        if (accounts.isEmpty()) {
            System.out.println("No accounts found in the bank.");
            return;
        }

        System.out.println("------------------------------------------------------------------------");
        System.out.printf("%-15s | %-25s | %-15s%n", "Account No.", "Holder Name", "Balance (Rs.)");
        System.out.println("------------------------------------------------------------------------");

        for (Account acc : accounts) {
            System.out.printf("%-15s | %-25s | Rs. %11.2f%n",
                    acc.getAccountNumber(),
                    truncate(acc.getHolderName(), 25),
                    acc.getBalance());
        }
        System.out.println("------------------------------------------------------------------------");
        System.out.printf("Total Money in Bank: Rs. %,11.2f | Total Accounts: %d%n", bank.getTotalMoney(), accounts.size());
    }

    private static void handleAccountStatement() {
        System.out.println("\n[Print Account Statement]");
        System.out.print("Enter account number: ");
        String accNo = scanner.nextLine().trim();

        try {
            Account account = bank.getAccount(accNo);
            String statement = StatementGenerator.generate(account);
            System.out.println(statement);
        } catch (AccountNotFoundException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private static void handleConcurrencyDemo() {
        System.out.println("\n[Multithreading Demo]");
        System.out.println("Coming in Phase 4");
    }

    /**
     * Reads a number as a string first and parses it inside try/catch to prevent crashes on bad input.
     */
    private static double readPositiveDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                double value = Double.parseDouble(input);
                if (value < 0) {
                    System.out.println("[Error] Value cannot be negative. Please try again.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("[Error] Invalid number format ('" + input + "'). Please enter a valid numeric value.");
            }
        }
    }

    private static String truncate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }
}
