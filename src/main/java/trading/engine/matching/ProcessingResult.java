package trading.engine.matching;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import trading.engine.model.Order;
import trading.engine.model.Trade;
import trading.engine.model.TradeType;
import trading.engine.validator.ValidationResult;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ProcessingResult {

    Logger log = LoggerFactory.getLogger(ProcessingResult.class);
    private final List<Order> validOrders;
    private final List<ValidationResult> rejectedOrders;
    private final List<Trade> executedTrades;
    private final OrderBookManager bookManager;

    public ProcessingResult(List<Order> validOrders,
                            List<ValidationResult> rejectedOrders,
                            List<Trade> executedTrades,
                            OrderBookManager bookManager) {
        this.validOrders = validOrders;
        this.rejectedOrders = rejectedOrders;
        this.executedTrades = executedTrades;
        this.bookManager = bookManager;
    }

    public List<Order> getValidOrders() {
        return validOrders;
    }

    public List<ValidationResult> getRejectedOrders() {
        return rejectedOrders;
    }

    public List<Trade> getExecutedTrades() {
        return executedTrades;
    }

    public OrderBookManager getBookManager() {
        return bookManager;
    }

    /**
     * Print detailed report
     */
    public void printDetailedReport() {

        log.info("DETAILED PROCESSING REPORT");


        // Summary
        log.info("SUMMARY:");
        log.info("Valid orders: " + validOrders.size());
        log.info("Rejected orders: " + rejectedOrders.size());
        log.info("Executed trades: " + executedTrades.size());

        double totalValue = executedTrades.stream()
                .mapToDouble(Trade::getTradeValue)
                .sum();
        log.info("Total trade value: ${}", String.format("%.2f", totalValue));


        // Rejected orders
        if (!rejectedOrders.isEmpty()) {
           log.info("REJECTED ORDERS:");
            rejectedOrders.stream()
                    .limit(10)
                    .forEach(result -> log.info("" + result));

            if (rejectedOrders.size() > 10) {
                log.info("... and {} more", rejectedOrders.size() - 10);

            }
        }

        // Trades by type
        if (!executedTrades.isEmpty()) {
           log.info("TRADES BY TYPE:");
            Map<TradeType, List<Trade>> tradesByType = executedTrades.stream()
                    .collect(Collectors.groupingBy(Trade::getTradeType));

            tradesByType.forEach((type, trades) -> {
                double value = trades.stream().mapToDouble(Trade::getTradeValue).sum();
                log.info("{}: {} trades, ${}", type, trades.size(), String.format("%.2f", value));

            });
        }

        // Unmatched orders
        log.info("UNMATCHED ORDERS IN BOOKS:");
        for (TradeType type : TradeType.values()) {
            int count = bookManager.getOrderBook(type).size();
            if (count > 0) {
                log.info("{}: {} orders waiting", type, count);
            }
        }


    }

}