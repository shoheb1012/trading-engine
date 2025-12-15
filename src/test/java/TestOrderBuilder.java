import trading.engine.model.Order;
import trading.engine.model.OrderType;
import trading.engine.model.TradeType;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

public class TestOrderBuilder {

    private static final AtomicInteger orderCounter = new AtomicInteger(1);

    private String orderId;
    private String traderId = "TRADER-TEST";
    private TradeType tradeType = TradeType.EQUITY;
    private OrderType orderType = OrderType.BUY;
    private double price = 100.0;
    private int quantity = 100;
    private String countryCode = "US";
    private LocalDateTime timestamp = LocalDateTime.now();

    public static TestOrderBuilder newOrder() {
        return new TestOrderBuilder();
    }

    public TestOrderBuilder buy() {
        this.orderType = OrderType.BUY;
        if (this.orderId == null) {
            this.orderId = "BUY-" + orderCounter.getAndIncrement();
        }
        return this;
    }

    public TestOrderBuilder sell() {
        this.orderType = OrderType.SELL;
        if (this.orderId == null) {
            this.orderId = "SELL-" + orderCounter.getAndIncrement();
        }
        return this;
    }

    public TestOrderBuilder equity() {
        this.tradeType = TradeType.EQUITY;
        return this;
    }

    public TestOrderBuilder forex() {
        this.tradeType = TradeType.FOREX;
        return this;
    }

    public TestOrderBuilder crypto() {
        this.tradeType = TradeType.CRYPTO;
        return this;
    }

    public TestOrderBuilder price(double price) {
        this.price = price;
        return this;
    }

    public TestOrderBuilder quantity(int quantity) {
        this.quantity = quantity;
        return this;
    }

    public TestOrderBuilder country(String countryCode) {
        this.countryCode = countryCode;
        return this;
    }

    public TestOrderBuilder trader(String traderId) {
        this.traderId = traderId;
        return this;
    }

    public TestOrderBuilder timestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
        return this;
    }

    public Order build() {
        if (orderId == null) {
            orderId = orderType + "-" + orderCounter.getAndIncrement();
        }

        return new Order.Builder()
                .orderId(orderId)
                .traderId(traderId)
                .tradeType(tradeType)
                .orderType(orderType)
                .price(price)
                .quantity(quantity)
                .countryCode(countryCode)
                .timestamp(timestamp)
                .build();
    }
}

