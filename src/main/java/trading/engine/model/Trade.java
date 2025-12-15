package trading.engine.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Trade {

    private final String tradeId;

    private final String buyOrderId;

    private final String sellOrderId;

    private final String buyTraderId;

    private final String sellTraderId;

    private final TradeType tradeType;

    private final double executionPrice;

    private final int executedQuantity;

    private final LocalDateTime executionTime;

    private final OrderStatus buyOrderStatus;

    private final OrderStatus sellOrderStatus;

    private Trade(Builder builder) {

        this.tradeId = builder.tradeId;

        this.buyOrderId = builder.buyOrderId;

        this.sellOrderId = builder.sellOrderId;

        this.buyTraderId = builder.buyTraderId;

        this.sellTraderId = builder.sellTraderId;

        this.tradeType = builder.tradeType;

        this.executionPrice = builder.executionPrice;

        this.executedQuantity = builder.executedQuantity;

        this.executionTime = builder.executionTime;

        this.buyOrderStatus = builder.buyOrderStatus;

        this.sellOrderStatus = builder.sellOrderStatus;
    }


    public String getTradeId() {
        return tradeId;
    }

    public String getBuyOrderId() {
        return buyOrderId;
    }

    public String getSellOrderId() {
        return sellOrderId;
    }

    public String getBuyTraderId() {
        return buyTraderId;
    }

    public String getSellTraderId() {
        return sellTraderId;
    }

    public TradeType getTradeType() {
        return tradeType;
    }

    public OrderStatus getBuyOrderStatus() {
        return buyOrderStatus;
    }

    public OrderStatus getSellOrderStatus() {
        return sellOrderStatus;
    }

    public double getExecutionPrice() {
        return executionPrice;
    }

    public int getExecutedQuantity() {
        return executedQuantity;
    }

    public LocalDateTime getExecutionTime() {
        return executionTime;
    }

    /**
     * Calculate total trade value
     */
    public double getTradeValue() {
        return executionPrice * executedQuantity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Trade trade = (Trade) o;
        return Objects.equals(tradeId, trade.tradeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tradeId);
    }

    @Override
    public String toString() {

        return "Trade{" +
                "id='" + tradeId + '\'' +
                ", type=" + tradeType +
                ", buy='" + buyOrderId + '\'' +
                ", sell='" + sellOrderId + '\'' +
                ", price=" + executionPrice +
                ", qty=" + executedQuantity +
                ", value=" + getTradeValue() +
                ", time=" + executionTime +
                '}';
    }


    public static class Builder {
        private String tradeId;
        private String buyOrderId;
        private String sellOrderId;
        private String buyTraderId;
        private String sellTraderId;
        private TradeType tradeType;
        private double executionPrice;
        private int executedQuantity;
        private LocalDateTime executionTime;
        private OrderStatus buyOrderStatus;
        private OrderStatus sellOrderStatus;

        public Builder tradeId(String tradeId) {
            this.tradeId = tradeId;
            return this;
        }

        public Builder buyOrderId(String buyOrderId) {
            this.buyOrderId = buyOrderId;
            return this;
        }

        public Builder sellOrderId(String sellOrderId) {
            this.sellOrderId = sellOrderId;
            return this;
        }

        public Builder buyTraderId(String buyTraderId) {
            this.buyTraderId = buyTraderId;
            return this;
        }

        public Builder sellTraderId(String sellTraderId) {
            this.sellTraderId = sellTraderId;
            return this;
        }

        public Builder tradeType(TradeType tradeType) {
            this.tradeType = tradeType;
            return this;
        }

        public Builder executionPrice(double executionPrice) {
            this.executionPrice = executionPrice;
            return this;
        }

        public Builder executedQuantity(int executedQuantity) {
            this.executedQuantity = executedQuantity;
            return this;
        }

        public Builder executionTime(LocalDateTime executionTime) {
            this.executionTime = executionTime;
            return this;
        }

        public Builder buyOrderStatus(OrderStatus buyOrderStatus) {
            this.buyOrderStatus = buyOrderStatus;
            return this;
        }

        public Builder sellOrderStatus(OrderStatus sellOrderStatus) {
            this.sellOrderStatus = sellOrderStatus;
            return this;
        }

        public Trade build() {

            return new Trade(this);
        }


    }
}