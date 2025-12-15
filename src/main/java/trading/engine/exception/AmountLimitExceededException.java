package trading.engine.exception;

public class AmountLimitExceededException extends RuntimeException{

    public AmountLimitExceededException(String msg)
    {
        super(msg);
    }
}
