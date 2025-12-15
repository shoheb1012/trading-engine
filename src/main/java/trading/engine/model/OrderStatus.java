package trading.engine.model;

public enum OrderStatus {
    PENDING,           // Order received but not yet matched
    PARTIALLY_FILLED,  // Part of the order quantity has been matched
    FILLED,            // Entire order quantity has been matched
    REJECTED           // Order failed validation
}
