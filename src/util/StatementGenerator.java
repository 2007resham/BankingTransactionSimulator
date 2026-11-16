package util;

import java.time.format.DateTimeFormatter;
import java.util.List;

import model.Account;
import model.Transaction;

/**
 * Utility class to generate formatted account statements.
 */
public class StatementGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    /**
     * Generates a detailed formatted statement for the given account.
     */
    public static String generate(Account account) {
        StringBuilder sb = new StringBuilder();

        sb.append("========================================================================\n");
        sb.append("                        JAVA NATIONAL BANK                              \n");
        sb.append("                         ACCOUNT STATEMENT                              \n");
        sb.append("========================================================================\n");
        sb.append(String.format("Account Number : %s%n", account.getAccountNumber()));
        sb.append(String.format("Holder Name    : %s%n", account.getHolderName()));
        sb.append(String.format("Generated On   : %s%n", java.time.LocalDateTime.now().format(DATE_FORMATTER)));
        sb.append("------------------------------------------------------------------------\n");
        sb.append(String.format("Opening Balance: Rs. %,10.2f%n", account.getOpeningBalance()));
        sb.append("------------------------------------------------------------------------\n");
        sb.append(String.format("%-6s | %-19s | %-13s | %-22s | %-12s | %-12s%n",
                "ID", "Date & Time", "Type", "Description", "Amount", "Balance After"));
        sb.append("------------------------------------------------------------------------\n");

        List<Transaction> history = account.getHistory();
        if (history.isEmpty()) {
            sb.append("No transactions recorded yet.\n");
        } else {
            for (Transaction tx : history) {
                String timeStr = tx.getTimestamp().format(DATE_FORMATTER);
                sb.append(String.format("%-6d | %-19s | %-13s | %-22s | Rs. %8.2f | Rs. %8.2f%n",
                        tx.getId(),
                        timeStr,
                        tx.getType(),
                        truncate(tx.getDescription(), 22),
                        tx.getAmount(),
                        tx.getBalanceAfter()
                ));
            }
        }

        sb.append("------------------------------------------------------------------------\n");
        sb.append(String.format("Closing Balance: Rs. %,10.2f%n", account.getBalance()));
        sb.append(String.format("Total Transactions: %d%n", history.size()));
        sb.append("========================================================================\n");

        return sb.toString();
    }

    /**
     * Helper method to truncate long descriptions to fit table columns.
     */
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
