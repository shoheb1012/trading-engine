package trading.engine.matching;



import trading.engine.model.Order;
import trading.engine.model.OrderStatus;
import trading.engine.model.Trade;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

public class MatchingEngine {

    private final OrderBook orderBook;
    private final List<Trade> executedTrades;
    private final ReentrantLock matchingLock;
    private final AtomicLong tradeIdGenerator;

    public MatchingEngine(OrderBook orderBook) {
        this.orderBook = orderBook;
        this.executedTrades = new ArrayList<>();
        this.matchingLock = new ReentrantLock();
        this.tradeIdGenerator = new AtomicLong(1);
    }


    public List<Trade> matchOrders() {
        matchingLock.lock();
        try {
            List<Trade> newTrades = new ArrayList<>();

            // Keep matching until no more matches possible
            while (true) {
                Order bestBuy = orderBook.peekBestBuy();
                Order bestSell = orderBook.peekBestSell();

                // Check if match is possible
                if (!canMatch(bestBuy, bestSell)) {
                    break;
                }

                // Execute the match
                Trade trade = executeMatch(bestBuy, bestSell);
                newTrades.add(trade);
                executedTrades.add(trade);

                // Remove fully filled orders from book
                if (bestBuy.isFilled()) {
                    orderBook.pollBestBuy();
                }
                if (bestSell.isFilled()) {
                    orderBook.pollBestSell();
                }
            }

            return newTrades;

        } finally {
            matchingLock.unlock();
        }
    }

    /**
     * Check if buy and sell orders can match
     */
    private boolean canMatch(Order buyOrder, Order sellOrder) {
        if (buyOrder == null || sellOrder == null) {
            return false;
        }

        // Both must have remaining quantity
        if (!buyOrder.hasRemainingQuantity() || !sellOrder.hasRemainingQuantity()) {
            return false;
        }

        // Buy price must be >= Sell price
        return buyOrder.getPrice() >= sellOrder.getPrice();
    }

    /**
     * Execute a match between buy and sell orders
     * Handles partial fills
     */
    private Trade executeMatch(Order buyOrder, Order sellOrder) {
        // Determine execution quantity (minimum of both remaining quantities)
        int executionQuantity = Math.min(
                buyOrder.getRemainingQuantity(),
                sellOrder.getRemainingQuantity()
        );

        // Execution price is the sell order price (standard market practice)
        double executionPrice = sellOrder.getPrice();

        // Update order quantities (synchronized method in Order class)
        buyOrder.reduceQuantity(executionQuantity);
        sellOrder.reduceQuantity(executionQuantity);

        OrderStatus buyOrderStatusAfterExecution = buyOrder.getStatus();
        OrderStatus sellOrderStatusAfterExecution = sellOrder.getStatus();

        // Create trade record
        Trade trade = new Trade.Builder()
                .tradeId(generateTradeId())
                .buyOrderId(buyOrder.getOrderId())
                .sellOrderId(sellOrder.getOrderId())
                .buyTraderId(buyOrder.getTraderId())
                .sellTraderId(sellOrder.getTraderId())
                .tradeType(buyOrder.getTradeType())
                .executionPrice(executionPrice)
                .executedQuantity(executionQuantity)
                .executionTime(LocalDateTime.now())
                .buyOrderStatus(buyOrderStatusAfterExecution)
                .sellOrderStatus(sellOrderStatusAfterExecution)
                .build();

        return trade;
    }

    /**
     * Generate unique trade ID
     */
    private String generateTradeId() {
        return String.format("TRADE-%d-%d",
                System.currentTimeMillis(),
                tradeIdGenerator.getAndIncrement()
        );
    }

    /**
     * Get all executed trades
     */
    public List<Trade> getExecutedTrades() {
        return new ArrayList<>(executedTrades);
    }

    /**
     * Get number of executed trades
     */
    public int getTradeCount() {
        return executedTrades.size();
    }

    /**
     * Get total trade value
     */
    public double getTotalTradeValue() {
        return executedTrades.stream()
                .mapToDouble(Trade::getTradeValue)
                .sum();
    }

    /**
     * Clear all executed trades (for testing)
     */
    public void clearTrades() {
        matchingLock.lock();
        try {
            executedTrades.clear();
        } finally {
            matchingLock.unlock();
        }
    }
}
