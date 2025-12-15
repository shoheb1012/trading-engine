package trading.engine.validator;

import trading.engine.model.Order;
import java.util.ArrayList;
import java.util.List;

public class ValidationService {

    private final List<Validator> validators;


    public ValidationService() {

        this.validators = new ArrayList<>();
        this.validators.add(new DataValidator());
        this.validators.add(new CountryValidator());
        this.validators.add(new AmountValidator());

    }


    public ValidationService(List<Validator> validators) {
        this.validators = new ArrayList<>(validators);
    }

    /**
     * Validate an order against all validators
     */
    public ValidationResult validate(Order order) {
        for (Validator validator : validators) {
            try {
                validator.validate(order);
            } catch (Exception e) {
                // Validation failed
                return ValidationResult.failure(
                        order,
                        validator.getValidatorName(),
                        e.getMessage()
                );
            }
        }

        // All validations passed
        return ValidationResult.success(order);
    }


    public List<ValidationResult> validateAll(List<Order> orders) {
        List<ValidationResult> results = new ArrayList<>();

        for (Order order : orders) {
            results.add(validate(order));
        }

        return results;
    }


    public void addValidator(Validator validator) {
        this.validators.add(validator);
    }
}