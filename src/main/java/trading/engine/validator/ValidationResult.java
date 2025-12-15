package trading.engine.validator;


import trading.engine.model.Order;

public class ValidationResult {

    private final Order order;
    private final boolean isValid;
    private final String validatorName;
    private final String errorMessage;

    private ValidationResult(Order order, boolean isValid, String validatorName, String errorMessage) {
        this.order = order;
        this.isValid = isValid;
        this.validatorName = validatorName;
        this.errorMessage = errorMessage;
    }

    /**
     * Create successful validation result
     */
    public static ValidationResult success(Order order) {
        return new ValidationResult(order, true, null, null);
    }

    /**
     * Create failed validation result
     */
    public static ValidationResult failure(Order order, String validatorName, String errorMessage) {
        return new ValidationResult(order, false, validatorName, errorMessage);
    }

    public Order getOrder() {
        return order;
    }

    public boolean isValid() {
        return isValid;
    }

    public boolean isInvalid() {
        return !isValid;
    }

    public String getValidatorName() {
        return validatorName;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    @Override
    public String toString() {
        if (isValid) {
            return String.format("VALID: %s", order.getOrderId());
        } else {
            return String.format("INVALID: %s - [%s] %s",
                    order.getOrderId(), validatorName, errorMessage);
        }
    }
}
