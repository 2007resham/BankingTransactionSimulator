package exception;

/**
 * Custom checked exception thrown when an account has insufficient funds
 * for a withdrawal or transfer operation.
 */
public class InsufficientFundsException extends Exception {

    public InsufficientFundsException(String message) {
        super(message);
    }
}
