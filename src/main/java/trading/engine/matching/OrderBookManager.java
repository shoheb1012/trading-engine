package trading.engine.matching;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import trading.engine.model.Order;
import trading.engine.model.TradeType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


public class OrderBookManager {

    Logger log = LoggerFactory.getLogger(OrderBookManager.class);
    private final Map<TradeType, OrderBook> orderBooks;

    public OrderBookManager() {
        this.orderBooks = new ConcurrentHashMap<>();

        // Initialize order book for each trade type
        for (TradeType type : TradeType.values()) {
            orderBooks.put(type, new OrderBook(type));
        }
    }

    /**
     * Get order book for specific trade type
     */
    public OrderBook getOrderBook(TradeType tradeType) {
        return orderBooks.get(tradeType);
    }

    /**
     * Add order to appropriate order book
     */
    public void addOrder(Order order) throws Exception {
        OrderBook book = getOrderBook(order.getTradeType());
        book.addOrder(order);
    }

    /**
     * Get all order books
     */
    public Map<TradeType, OrderBook> getAllOrderBooks() {
        return orderBooks;
    }

    /**
     * Get total order count across all books
     */
    public int getTotalOrderCount() {
        return orderBooks.values().stream()
                .mapToInt(OrderBook::size)
                .sum();
    }

    /**
     * Print summary
     */
    public void printSummary() {

        log.info("ORDER BOOK SUMMARY");
        orderBooks.forEach((type, book) -> {
                    log.info("{}: {} buy, {} sell (total: {})",
                            type, book.buyOrderCount(), book.sellOrderCount(), book.size());
                });

        log.info("Total: {} orders", getTotalOrderCount());

    }
}
