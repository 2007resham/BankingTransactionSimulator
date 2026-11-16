package exception;

/**
 * Custom checked exception thrown when an account cannot be found in the system.
 */
public class AccountNotFoundException extends Exception {

    public AccountNotFoundException(String message) {
        super(message);
    }
}
