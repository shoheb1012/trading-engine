package trading.engine.validator;



import trading.engine.exception.InvalidCountryException;
import trading.engine.model.Order;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class CountryValidator implements Validator{

    private static final Set<String> APPROVED_COUNTRIES = new HashSet<>(
            Arrays.asList("US", "UK", "IN", "SG", "JP", "DE", "FR"));

    @Override
    public void validate(Order order) throws InvalidCountryException {

        String countryCode = order.getCountryCode();

        if (countryCode == null || countryCode.trim().isEmpty()) {
            throw new InvalidCountryException(
                    "Country code cannot be null or empty for order: " + order.getOrderId()
            );
        }

        String normalizedCountryCode = countryCode.trim().toUpperCase();

        if (!APPROVED_COUNTRIES.contains(countryCode)) {
            throw new InvalidCountryException("Order " + order.getOrderId() + " rejected: invalid country " + countryCode);
        }
    }

    @Override
    public String getValidatorName() {
        return "CountryValidator";
    }

}

