# Banking Transaction Simulator

This project is a Java console-based application designed to simulate banking transactions. It provides functionality to manage bank accounts, perform deposits, withdrawals, and inter-account transfers while ensuring thread safety in a multi-threaded environment. It was developed as a college project to demonstrate core Java concepts and concurrency handling.

## Team
| Roll No | Name | Responsibility |
| :--- | :--- | :--- |
| 2510992805 | Resham Singh | Threads, ExecutorService, concurrency demos |
| 2510992825 | Sheikh Aminul Sabeer | Account and Transaction models, history management |
| 2510992852 | Daksh Perswal | Bank service, ConcurrentHashMap, transfers, deadlock avoidance |
| 2510992890 | Ramandeep Singh Bhatia | Main menu, exceptions, statement generator, documentation |

## Features
- Dynamic account creation and management.
- Secure deposit, withdrawal, and transfer operations.
- Detailed, formatted account transaction statements.
- Thread-safe operations allowing concurrent users.
- Multithreading simulation and race condition demonstration.
- Robust input validation and exception handling.

## Requirements Coverage
| Requirement | Class | Method |
| :--- | :--- | :--- |
| Create multiple accounts | `Bank` | `createAccount` |
| Deposit and withdrawal | `Account` | `deposit`, `withdraw` |
| Multiple threads at once | `ConcurrencyDemo` | `run` |
| Transaction history | `Account` | `getHistory` |
| Account statements | `StatementGenerator` | `generate` |
| Transfers | `Bank` | `transfer` |
| Balances before and after | `Main` | `handleDeposit`, `handleWithdraw`, `handleTransfer` |
| Transaction consistency | `ConcurrencyDemo` | `CONSISTENCY CHECK` |

## Project Structure
- `src/Main.java`: Interactive command-line interface.
- `src/exception/`: Custom exceptions (`InsufficientFundsException`, etc.) for clean error handling.
- `src/model/`: Data models for `Account`, `Transaction`, and `TransactionType`.
- `src/service/`: Logic for `Bank` service, `ConcurrencyDemo`, and `RaceConditionDemo`.
- `src/util/`: Utility for `StatementGenerator` functionality.

## Java Concepts Used
- **Collections Framework**: `ConcurrentHashMap` for storing accounts and `ArrayList` for storing transaction histories.
- **Enums**: `TransactionType` defines fixed categories of transactions.
- **Custom Exceptions**: Used to clearly communicate specific error conditions (insufficient funds, invalid amounts).
- **ReentrantLock**: Used per account to ensure thread-safe operations during concurrent access.
- **ExecutorService**: Used for managing thread pools in concurrency simulations.
- **AtomicLong/AtomicInteger**: Used for thread-safe counters in the concurrency demo.
- **Immutable Classes**: `Transaction` class is immutable to prevent data tampering.
- **LocalDateTime**: Used for accurate timestamping of transactions.

## Concurrency Safety
This application uses per-account `ReentrantLock` to prevent data races. When performing transfers, we lock two accounts simultaneously. To avoid deadlocks (where two threads hold locks the other needs), we always lock accounts in a fixed order (by account number). Consistency is verified by comparing total money balances before and after operations, and by validating individual account histories.

## How to Compile and Run
Ensure you have JDK 17+ installed.

### Using Windows (run.bat)
1. Double-click `run.bat` or run it from the command prompt.

### Manual Commands
```cmd
dir /s /b src\*.java > sources.txt
javac --release 17 -d out @sources.txt
java -cp out Main
```

## Sample Output (Consistency Demo)
```text
================================
CONSISTENCY CHECK 1: PASSED
================================
Account ACC1001: PASSED | Txns: 63
Account ACC1002: PASSED | Txns: 73
Account ACC1003: PASSED | Txns: 67
Account ACC1004: PASSED | Txns: 64
================================
CONSISTENCY CHECK 2: PASSED
================================
```

## Limitations and Future Work
- The application stores data in-memory only; data is lost on exit.
- Uses `double` for money (simpler for explanation, but `BigDecimal` is preferred for financial applications to avoid rounding errors).
- Console-only interface.

hii