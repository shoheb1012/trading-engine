package trading.engine.validator;


import trading.engine.model.Order;

public interface Validator {

    void validate(Order order) throws Exception;

    String getValidatorName();
}
