package trading.engine.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Order {

    private final String orderId;

    private final String traderId;

    private final TradeType tradeType;

    private final OrderType orderType;

    private final double price;

    private final int quantity;

    private final String countryCode;

    private final LocalDateTime timestamp;


    private volatile int remainingQuantity;

    private volatile OrderStatus status;


    private Order(Builder builder) {

        this.orderId = builder.orderId;

        this.traderId = builder.traderId;

        this.tradeType = builder.tradeType;

        this.orderType = builder.orderType;

        this.price = builder.price;

        this.quantity = builder.quantity;

        this.countryCode = builder.countryCode;

        this.timestamp = builder.timestamp;

        this.remainingQuantity = builder.quantity;

        this.status = OrderStatus.PENDING;
    }

    // Getters
    public String getOrderId() {
        return orderId;
    }

    public String getTraderId() {
        return traderId;
    }

    public TradeType getTradeType() {
        return tradeType;
    }

    public OrderType getOrderType() {
        return orderType;
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public OrderStatus getStatus() {
        return status;
    }

    /**
     * Calculate the total value of the order
     */
    public double getOrderValue() {
        return price * quantity;
    }


    // Check if order is completely filled

    public boolean isFilled() {
        return remainingQuantity == 0;
    }

    /**
     * Check if order has remaining quantity to match
     */
    public boolean hasRemainingQuantity() {
        return remainingQuantity > 0;
    }

    /**
     * Reduce remaining quantity when order is partially/fully matched
     * Thread-safe method
     */
    public synchronized void reduceQuantity(int matchedQuantity) {
        if (matchedQuantity > remainingQuantity) {
            throw new IllegalArgumentException(
                    "Cannot reduce quantity by " + matchedQuantity +
                            " when only " + remainingQuantity + " remains"
            );
        }

        this.remainingQuantity -= matchedQuantity;

        if (this.remainingQuantity == 0) {
            this.status = OrderStatus.FILLED;
        } else if (this.remainingQuantity < this.quantity) {
            this.status = OrderStatus.PARTIALLY_FILLED;
        }
    }



    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Order order = (Order) o;
        return Objects.equals(orderId, order.orderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId);
    }

    @Override
    public String toString() {
        return String.format(
                "Order{id='%s', trader='%s', type=%s, %s, price=%.2f, qty=%d/%d, country=%s, status=%s, time=%s}",
                orderId, traderId, tradeType, orderType, price,
                remainingQuantity, quantity, countryCode, status, timestamp
        );
    }

    public static class Builder {

        private String orderId;

        private String traderId;

        private TradeType tradeType;

        private OrderType orderType;

        private double price;

        private int quantity;

        private String countryCode;

        private LocalDateTime timestamp;

        public Builder orderId(String orderId) {
            this.orderId = orderId;
            return this;
        }

        public Builder traderId(String traderId) {
            this.traderId = traderId;
            return this;
        }

        public Builder tradeType(TradeType tradeType) {
            this.tradeType = tradeType;
            return this;
        }

        public Builder orderType(OrderType orderType) {
            this.orderType = orderType;
            return this;
        }

        public Builder price(double price) {
            this.price = price;
            return this;
        }

        public Builder quantity(int quantity) {
            this.quantity = quantity;
            return this;
        }

        public Builder countryCode(String countryCode) {
            this.countryCode = countryCode;
            return this;
        }

        public Builder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }


        public Order build() {
            return new Order(this);
        }

    }
}
