package trading.engine.validator;


import trading.engine.exception.InvalidOrderDataException;
import trading.engine.model.Order;

public class DataValidator implements Validator {

    @Override
    public void validate(Order order) throws InvalidOrderDataException {

        // Order ID validation
        if (order.getOrderId() == null || order.getOrderId().trim().isEmpty()) {
            throw new InvalidOrderDataException("Order ID cannot be null or empty");
        }

        // Trader ID validation
        if (order.getTraderId() == null || order.getTraderId().trim().isEmpty()) {
            throw new InvalidOrderDataException(
                    "Trader ID cannot be null or empty for order: " + order.getOrderId());
        }

        // Trade Type validation
        if (order.getTradeType() == null) {
            throw new InvalidOrderDataException(
                    "Trade type cannot be null for order: " + order.getOrderId()
            );
        }

        // Order Type validation
        if (order.getOrderType() == null) {
            throw new InvalidOrderDataException(
                    "Order type cannot be null for order: " + order.getOrderId()
            );
        }

        // Price validation
        if (order.getPrice() <= 0) {
            throw new InvalidOrderDataException("Price must be positive Order Id"+order.getOrderId()+" got the Price"+order.getPrice());
        }


        // Quantity validation
        if (order.getQuantity() <= 0) {
            throw new InvalidOrderDataException(
                    ("Quantity must be positive for order  Got: "+
                            order.getOrderId()+" got quantity "+order.getQuantity()));
        }

        // Country code validation (format only)
        if (order.getCountryCode() == null || order.getCountryCode().length() != 2) {
            throw new InvalidOrderDataException(
                    "Country code must be 2-letter ISO code for order "+order.getOrderId()+" Got: "+order.getCountryCode());

        }

        // Timestamp validation
        if (order.getTimestamp() == null) {
            throw new InvalidOrderDataException(
                    "Timestamp cannot be null for order: " + order.getOrderId()
            );
        }
    }

    @Override
    public String getValidatorName() {
        return "DataValidator";
    }
}
