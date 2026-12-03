package splitter.exception;

public class InvalidAmountException extends SplitterException {
    private static final long serialVersionUID = 1L;

    public InvalidAmountException(String message) {
        super(message);
    }
}
