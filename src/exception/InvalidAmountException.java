package exception;

/**
 * Custom checked exception thrown when an invalid transaction amount
 * (such as zero or negative) is provided.
 */
public class InvalidAmountException extends Exception {

    public InvalidAmountException(String message) {
        super(message);
    }
}
