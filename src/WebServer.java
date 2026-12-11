import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

import exception.AccountNotFoundException;
import exception.InsufficientFundsException;
import exception.InvalidAmountException;
import model.Account;
import model.Transaction;
import service.Bank;
import service.ConcurrencyDemo;
import service.RaceConditionDemo;
import util.StatementGenerator;

/**
 * Lightweight built-in HTTP server for the Banking Transaction Simulator web frontend.
 * Uses only standard Java 17 libraries (jdk.httpserver) and delegates every banking
 * operation directly to the existing Bank, Account, StatementGenerator, ConcurrencyDemo,
 * and RaceConditionDemo classes.
 */
public class WebServer {

    private static final int DEFAULT_PORT = 8080;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    // Shared Bank instance backed by ConcurrentHashMap and per-account ReentrantLock
    private static final Bank bank = new Bank();

    // Lock used only when temporarily redirecting System.out to capture demo output safely
    private static final Object DEMO_CAPTURE_LOCK = new Object();

    private static final Path WEB_ROOT = Paths.get("web").toAbsolutePath().normalize();

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Invalid port argument '" + args[0] + "'. Using default port " + DEFAULT_PORT + ".");
            }
        }

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

            // Static web frontend files (index.html, styles.css, app.js)
            server.createContext("/", new StaticFileHandler());

            // REST-style API routes mapping 1-to-1 with Main.java menu options 1-8
            server.createContext("/api/accounts/create", new CreateAccountHandler());
            server.createContext("/api/accounts", new ListAccountsHandler());
            server.createContext("/api/deposit", new DepositHandler());
            server.createContext("/api/withdraw", new WithdrawHandler());
            server.createContext("/api/transfer", new TransferHandler());
            server.createContext("/api/statement", new StatementHandler());
            server.createContext("/api/demo/concurrency", new ConcurrencyDemoHandler());
            server.createContext("/api/demo/race", new RaceConditionDemoHandler());

            // Use a thread pool so concurrent browser requests hit Bank simultaneously,
            // exercising the same thread-safe locks used in the console simulator.
            server.setExecutor(Executors.newFixedThreadPool(8));
            server.start();

            printBanner(port);
        } catch (BindException e) {
            System.out.println("[ERROR] Port " + port + " is already in use.");
            System.out.println("Close the other process or run with another port, e.g.: java -cp out WebServer 8081");
        } catch (IOException e) {
            System.out.println("[ERROR] Could not start web server: " + e.getMessage());
        }
    }

    private static void printBanner(int port) {
        System.out.println("========================================================================");
        System.out.println("                        JAVA NATIONAL BANK                              ");
        System.out.println("              Banking Transaction Simulator - Web Frontend              ");
        System.out.println("  Team: Resham Singh | Sheikh Aminul Sabeer | Daksh Perswal | Ramandeep ");
        System.out.println("========================================================================");
        System.out.println("Server running at : http://localhost:" + port);
        System.out.println("Serving files from: " + WEB_ROOT);
        System.out.println("Press Ctrl+C in this terminal to stop the server.");
        System.out.println("------------------------------------------------------------------------");
    }

    /**
     * Serves HTML, CSS, and JavaScript files from the web/ directory.
     */
    private static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Only GET is allowed for static files."));
                return;
            }

            String requestPath = exchange.getRequestURI().getPath();
            if ("/".equals(requestPath) || requestPath.isEmpty()) {
                requestPath = "/index.html";
            }

            String relativePath = requestPath.substring(1);
            Path targetFile = WEB_ROOT.resolve(relativePath).normalize();

            // Prevent directory traversal outside the web/ folder
            if (!targetFile.startsWith(WEB_ROOT) || !Files.exists(targetFile) || Files.isDirectory(targetFile)) {
                byte[] notFound = "404 - File Not Found".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(404, notFound.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(notFound);
                }
                return;
            }

            String contentType = detectContentType(targetFile.toString());
            byte[] fileBytes = Files.readAllBytes(targetFile);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(200, fileBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(fileBytes);
            }
        }
    }

    /**
     * Option 1: Create Account (matches Main.handleCreateAccount).
     */
    private static class CreateAccountHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use POST to create an account."));
                return;
            }

            Map<String, String> params = parseFormBody(exchange);
            String holderName = trimOrEmpty(params.get("holderName"));
            String rawBalance = trimOrEmpty(params.get("openingBalance"));

            if (holderName.isEmpty()) {
                sendJson(exchange, 400, errorJson("ValidationError", "Holder name cannot be empty."));
                return;
            }

            try {
                double openingBalance = parseAmount(rawBalance);
                if (openingBalance < 0) {
                    // Validate before bank.createAccount so accountCounter is not incremented on invalid input
                    sendJson(exchange, 400, errorJson("InvalidAmountException",
                            "Opening balance cannot be negative: " + openingBalance));
                    return;
                }

                Account account = bank.createAccount(holderName, openingBalance);
                StringBuilder json = new StringBuilder();
                json.append("{");
                json.append("\"ok\":true,");
                json.append("\"message\":\"Account created successfully!\",");
                json.append("\"account\":").append(accountToJson(account));
                json.append("}");
                sendJson(exchange, 200, json.toString());

            } catch (NumberFormatException e) {
                sendJson(exchange, 400, errorJson("NumberFormatException",
                        "Invalid number format ('" + rawBalance + "'). Please enter a valid numeric value."));
            } catch (InvalidAmountException e) {
                sendJson(exchange, 400, errorJson("InvalidAmountException", e.getMessage()));
            }
        }
    }

    /**
     * Option 5: View All Account Balances (matches Main.handleViewAllAccounts).
     */
    private static class ListAccountsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use GET to list accounts."));
                return;
            }

            List<Account> accounts = bank.getAllAccounts();
            double totalMoney = bank.getTotalMoney();

            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"ok\":true,");
            json.append("\"totalMoney\":").append(formatJsonNumber(totalMoney)).append(",");
            json.append("\"totalAccounts\":").append(accounts.size()).append(",");
            json.append("\"accounts\":[");
            for (int i = 0; i < accounts.size(); i++) {
                if (i > 0) {
                    json.append(",");
                }
                json.append(accountToJson(accounts.get(i)));
            }
            json.append("]}");
            sendJson(exchange, 200, json.toString());
        }
    }

    /**
     * Option 2: Deposit Money (matches Main.handleDeposit).
     */
    private static class DepositHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use POST to deposit money."));
                return;
            }

            Map<String, String> params = parseFormBody(exchange);
            String accNo = trimOrEmpty(params.get("accountNumber"));
            String rawAmount = trimOrEmpty(params.get("amount"));

            try {
                Account account = bank.getAccount(accNo);
                double balanceBefore = account.getBalance();
                double amount = parseAmount(rawAmount);

                bank.deposit(accNo, amount);
                double balanceAfter = account.getBalance();

                StringBuilder json = new StringBuilder();
                json.append("{");
                json.append("\"ok\":true,");
                json.append("\"message\":\"Deposit completed successfully.\",");
                json.append("\"accountNumber\":").append(quote(account.getAccountNumber())).append(",");
                json.append("\"holderName\":").append(quote(account.getHolderName())).append(",");
                json.append("\"amount\":").append(formatJsonNumber(amount)).append(",");
                json.append("\"balanceBefore\":").append(formatJsonNumber(balanceBefore)).append(",");
                json.append("\"balanceAfter\":").append(formatJsonNumber(balanceAfter));
                json.append("}");
                sendJson(exchange, 200, json.toString());

            } catch (NumberFormatException e) {
                sendJson(exchange, 400, errorJson("NumberFormatException",
                        "Invalid number format ('" + rawAmount + "'). Please enter a valid numeric value."));
            } catch (AccountNotFoundException e) {
                sendJson(exchange, 404, errorJson("AccountNotFoundException", e.getMessage()));
            } catch (InvalidAmountException e) {
                sendJson(exchange, 400, errorJson("InvalidAmountException", e.getMessage()));
            }
        }
    }

    /**
     * Option 3: Withdraw Money (matches Main.handleWithdraw).
     */
    private static class WithdrawHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use POST to withdraw money."));
                return;
            }

            Map<String, String> params = parseFormBody(exchange);
            String accNo = trimOrEmpty(params.get("accountNumber"));
            String rawAmount = trimOrEmpty(params.get("amount"));

            try {
                Account account = bank.getAccount(accNo);
                double balanceBefore = account.getBalance();
                double amount = parseAmount(rawAmount);

                bank.withdraw(accNo, amount);
                double balanceAfter = account.getBalance();

                StringBuilder json = new StringBuilder();
                json.append("{");
                json.append("\"ok\":true,");
                json.append("\"message\":\"Withdrawal completed successfully.\",");
                json.append("\"accountNumber\":").append(quote(account.getAccountNumber())).append(",");
                json.append("\"holderName\":").append(quote(account.getHolderName())).append(",");
                json.append("\"amount\":").append(formatJsonNumber(amount)).append(",");
                json.append("\"balanceBefore\":").append(formatJsonNumber(balanceBefore)).append(",");
                json.append("\"balanceAfter\":").append(formatJsonNumber(balanceAfter));
                json.append("}");
                sendJson(exchange, 200, json.toString());

            } catch (NumberFormatException e) {
                sendJson(exchange, 400, errorJson("NumberFormatException",
                        "Invalid number format ('" + rawAmount + "'). Please enter a valid numeric value."));
            } catch (AccountNotFoundException e) {
                sendJson(exchange, 404, errorJson("AccountNotFoundException", e.getMessage()));
            } catch (InvalidAmountException e) {
                sendJson(exchange, 400, errorJson("InvalidAmountException", e.getMessage()));
            } catch (InsufficientFundsException e) {
                sendJson(exchange, 400, errorJson("InsufficientFundsException", e.getMessage()));
            }
        }
    }

    /**
     * Option 4: Transfer Money (matches Main.handleTransfer and Bank.transfer deadlock-free locking).
     */
    private static class TransferHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use POST to transfer money."));
                return;
            }

            Map<String, String> params = parseFormBody(exchange);
            String fromAccNo = trimOrEmpty(params.get("fromAccountNumber"));
            String toAccNo = trimOrEmpty(params.get("toAccountNumber"));
            String rawAmount = trimOrEmpty(params.get("amount"));

            try {
                Account fromAccount = bank.getAccount(fromAccNo);
                Account toAccount = bank.getAccount(toAccNo);

                double fromBefore = fromAccount.getBalance();
                double toBefore = toAccount.getBalance();
                double amount = parseAmount(rawAmount);

                // Compute the same lock order Bank.transfer uses (compareTo) for educational display
                String firstLockAcc;
                String secondLockAcc;
                if (fromAccNo.compareTo(toAccNo) < 0) {
                    firstLockAcc = fromAccNo;
                    secondLockAcc = toAccNo;
                } else {
                    firstLockAcc = toAccNo;
                    secondLockAcc = fromAccNo;
                }

                bank.transfer(fromAccNo, toAccNo, amount);

                double fromAfter = fromAccount.getBalance();
                double toAfter = toAccount.getBalance();

                StringBuilder json = new StringBuilder();
                json.append("{");
                json.append("\"ok\":true,");
                json.append("\"message\":\"Transfer completed successfully.\",");
                json.append("\"fromAccountNumber\":").append(quote(fromAccNo)).append(",");
                json.append("\"toAccountNumber\":").append(quote(toAccNo)).append(",");
                json.append("\"firstLock\":").append(quote(firstLockAcc)).append(",");
                json.append("\"secondLock\":").append(quote(secondLockAcc)).append(",");
                json.append("\"amount\":").append(formatJsonNumber(amount)).append(",");
                json.append("\"fromBefore\":").append(formatJsonNumber(fromBefore)).append(",");
                json.append("\"fromAfter\":").append(formatJsonNumber(fromAfter)).append(",");
                json.append("\"toBefore\":").append(formatJsonNumber(toBefore)).append(",");
                json.append("\"toAfter\":").append(formatJsonNumber(toAfter));
                json.append("}");
                sendJson(exchange, 200, json.toString());

            } catch (NumberFormatException e) {
                sendJson(exchange, 400, errorJson("NumberFormatException",
                        "Invalid number format ('" + rawAmount + "'). Please enter a valid numeric value."));
            } catch (AccountNotFoundException e) {
                sendJson(exchange, 404, errorJson("AccountNotFoundException", e.getMessage()));
            } catch (InvalidAmountException e) {
                sendJson(exchange, 400, errorJson("InvalidAmountException", e.getMessage()));
            } catch (InsufficientFundsException e) {
                sendJson(exchange, 400, errorJson("InsufficientFundsException", e.getMessage()));
            }
        }
    }

    /**
     * Option 6: Print Account Statement (uses StatementGenerator.generate and Account.getHistory).
     */
    private static class StatementHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use GET to fetch an account statement."));
                return;
            }

            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getRawQuery());
            String accNo = trimOrEmpty(query.get("accountNumber"));

            try {
                Account account = bank.getAccount(accNo);
                String formattedStatement = StatementGenerator.generate(account);
                List<Transaction> history = account.getHistory();

                StringBuilder json = new StringBuilder();
                json.append("{");
                json.append("\"ok\":true,");
                json.append("\"account\":").append(accountToJson(account)).append(",");
                json.append("\"statementText\":").append(quote(formattedStatement)).append(",");
                json.append("\"transactions\":[");
                for (int i = 0; i < history.size(); i++) {
                    if (i > 0) {
                        json.append(",");
                    }
                    Transaction tx = history.get(i);
                    json.append("{");
                    json.append("\"id\":").append(tx.getId()).append(",");
                    json.append("\"accountNumber\":").append(quote(tx.getAccountNumber())).append(",");
                    json.append("\"type\":").append(quote(tx.getType().name())).append(",");
                    json.append("\"amount\":").append(formatJsonNumber(tx.getAmount())).append(",");
                    json.append("\"balanceAfter\":").append(formatJsonNumber(tx.getBalanceAfter())).append(",");
                    json.append("\"timestamp\":").append(quote(tx.getTimestamp().format(DATE_FORMATTER))).append(",");
                    json.append("\"description\":").append(quote(tx.getDescription()));
                    json.append("}");
                }
                json.append("]}");
                sendJson(exchange, 200, json.toString());

            } catch (AccountNotFoundException e) {
                sendJson(exchange, 404, errorJson("AccountNotFoundException", e.getMessage()));
            }
        }
    }

    /**
     * Option 7: Run Multithreading Demo (executes the exact existing ConcurrencyDemo class).
     */
    private static class ConcurrencyDemoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use POST to run the multithreading demo."));
                return;
            }

            String output = captureDemoOutput(new Runnable() {
                @Override
                public void run() {
                    new ConcurrencyDemo().run();
                }
            });

            String json = "{\"ok\":true,\"rawOutput\":" + quote(output) + "}";
            sendJson(exchange, 200, json);
        }
    }

    /**
     * Option 8: Race Condition Demo (executes the exact existing RaceConditionDemo class).
     */
    private static class RaceConditionDemoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 405, errorJson("MethodNotAllowed", "Use POST to run the race condition demo."));
                return;
            }

            String output = captureDemoOutput(new Runnable() {
                @Override
                public void run() {
                    new RaceConditionDemo().run();
                }
            });

            String json = "{\"ok\":true,\"rawOutput\":" + quote(output) + "}";
            sendJson(exchange, 200, json);
        }
    }

    /**
     * Synchronizes System.out redirection so running ConcurrencyDemo or RaceConditionDemo
     * captures the exact console output without changing those existing Java classes.
     */
    private static String captureDemoOutput(Runnable demoTask) {
        synchronized (DEMO_CAPTURE_LOCK) {
            PrintStream originalOut = System.out;
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            PrintStream captureStream = new PrintStream(buffer, true, StandardCharsets.UTF_8);
            System.setOut(captureStream);
            try {
                demoTask.run();
            } finally {
                captureStream.flush();
                System.setOut(originalOut);
            }
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }

    private static double parseAmount(String rawValue) throws NumberFormatException {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            throw new NumberFormatException("empty");
        }
        double value = Double.parseDouble(rawValue.trim());
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new NumberFormatException("non-finite");
        }
        return value;
    }

    private static Map<String, String> parseFormBody(HttpExchange exchange) throws IOException {
        String body = readStream(exchange.getRequestBody());
        return parseKeyValuePairs(body);
    }

    private static Map<String, String> parseQueryParams(String rawQuery) {
        return parseKeyValuePairs(rawQuery);
    }

    private static Map<String, String> parseKeyValuePairs(String encoded) {
        Map<String, String> result = new HashMap<>();
        if (encoded == null || encoded.isEmpty()) {
            return result;
        }
        String[] pairs = encoded.split("&");
        for (int i = 0; i < pairs.length; i++) {
            String pair = pairs[i];
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                result.put(key, val);
            } else if (!pair.isEmpty()) {
                String key = URLDecoder.decode(pair, StandardCharsets.UTF_8);
                result.put(key, "");
            }
        }
        return result;
    }

    private static String readStream(InputStream input) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int bytesRead;
        while ((bytesRead = input.read(chunk)) != -1) {
            buffer.write(chunk, 0, bytesRead);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static String accountToJson(Account account) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"accountNumber\":").append(quote(account.getAccountNumber())).append(",");
        sb.append("\"holderName\":").append(quote(account.getHolderName())).append(",");
        sb.append("\"openingBalance\":").append(formatJsonNumber(account.getOpeningBalance())).append(",");
        sb.append("\"balance\":").append(formatJsonNumber(account.getBalance())).append(",");
        sb.append("\"transactionCount\":").append(account.getHistory().size());
        sb.append("}");
        return sb.toString();
    }

    private static String errorJson(String exceptionName, String message) {
        return "{\"ok\":false,\"exception\":" + quote(exceptionName) + ",\"message\":" + quote(message) + "}";
    }

    private static void sendJson(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String detectContentType(String fileName) {
        if (fileName.endsWith(".html")) {
            return "text/html; charset=UTF-8";
        }
        if (fileName.endsWith(".css")) {
            return "text/css; charset=UTF-8";
        }
        if (fileName.endsWith(".js")) {
            return "application/javascript; charset=UTF-8";
        }
        return "application/octet-stream";
    }

    private static String trimOrEmpty(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }

    private static String formatJsonNumber(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        sb.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
