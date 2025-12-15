package trading.engine.exception;

public class InvalidOrderDataException extends RuntimeException{

    public InvalidOrderDataException(String msg)
    {
        super(msg);
    }
}
