package trading.engine.service;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import trading.engine.matching.OrderBook;
import trading.engine.matching.OrderBookManager;
import trading.engine.matching.ProcessingResult;
import trading.engine.model.Order;
import trading.engine.model.OrderStatus;
import trading.engine.model.Trade;
import trading.engine.model.TradeType;
import trading.engine.util.CSVWriter;
import trading.engine.validator.ValidationResult;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static trading.engine.model.OrderStatus.PARTIALLY_FILLED;
import static trading.engine.model.OrderType.BUY;


public class ReportGenerator {

    Logger log = LoggerFactory.getLogger(ReportGenerator.class);
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String outputDirectory;

    public ReportGenerator(String outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    /**
     * Generate all reports from processing result
     */
    public void generateAllReports(ProcessingResult result) throws IOException {

        log.info("GENERATING CSV REPORTS");


        // Generate each report
        generateExecutedTradesReport(result.getExecutedTrades());
        generateUnmatchedOrdersReport(result.getBookManager());
        generateRejectedOrdersReport(result.getRejectedOrders());
        generateExecutionSummaryReport(result);

       log.info(" All reports generated successfully!");
        log.info("  Output directory: {}" , outputDirectory);

    }

    /**
     * 1. Generate executed trades report
     */
    private void generateExecutedTradesReport(List<Trade> trades) throws IOException {
        String filePath = outputDirectory + "/executed_trades.csv";

        String[] headers = {
                "TradeId",
                "TradeType",
                "BuyOrderId",
                "BuyOrderStatus",
                "SellOrderId",
                "SellOrderStatus",
                "BuyTraderId",
                "SellTraderId",
                "ExecutionPrice",
                "Quantity",
                "TradeValue",
                "ExecutionTime"
        };

        List<String[]> rows = new ArrayList<>();

        for (Trade trade : trades) {
            rows.add(new String[]{
                    trade.getTradeId(),
                    trade.getTradeType().toString(),
                    trade.getBuyOrderId(),
                    trade.getBuyOrderStatus().toString(),   // ← NEW
                    trade.getSellOrderId(),
                    trade.getSellOrderStatus().toString(),  // ← NEW
                    trade.getBuyTraderId(),
                    trade.getSellTraderId(),
                    String.format("%.2f", trade.getExecutionPrice()),
                    String.valueOf(trade.getExecutedQuantity()),
                    String.format("%.2f", trade.getTradeValue()),
                    trade.getExecutionTime().format(TIMESTAMP_FORMAT)
            });
        }

        CSVWriter.writeCSV(filePath, headers, rows);
       log.info(" Generated: executed_trades.csv ({} orders)", rows.size());
    }

    /**
     * 2. Generate unmatched orders report
     */
    private void generateUnmatchedOrdersReport(OrderBookManager bookManager) throws IOException {
        String filePath = outputDirectory + "/unmatched_orders.csv";

        String[] headers = {
                "OrderId", "TraderId", "TradeType", "OrderType", "Price",
                "OriginalQuantity", "RemainingQuantity", "Status", "CountryCode",
                "Timestamp", "Reason"
        };

        List<String[]> rows = new ArrayList<>();

        // Collect all unmatched orders from all order books
        for (TradeType type : TradeType.values()) {
            OrderBook book = bookManager.getOrderBook(type);
            List<Order> unmatchedOrders = book.getAllOrders();

            for (Order order : unmatchedOrders) {
                String reason = determineUnmatchedReason(order, book);

                rows.add(new String[]{
                        order.getOrderId(),
                        order.getTraderId(),
                        order.getTradeType().toString(),
                        order.getOrderType().toString(),
                        String.format("%.2f", order.getPrice()),
                        String.valueOf(order.getQuantity()),
                        String.valueOf(order.getRemainingQuantity()),
                        order.getStatus().toString(),
                        order.getCountryCode(),
                        order.getTimestamp().format(TIMESTAMP_FORMAT),
                        reason
                });
            }
        }

        CSVWriter.writeCSV(filePath, headers, rows);
        log.info("Generated: unmatched_orders.csv ({} orders)", rows.size());
    }

    /**
     * Determine why an order is unmatched
     */
    private String determineUnmatchedReason(Order order, OrderBook book) {
        if (order.getStatus() == PARTIALLY_FILLED) {
            return "Partially filled - waiting for more counterparty orders";
        }

        // Check if there are any counter orders
        if (order.getOrderType() == BUY) {
            if (book.sellOrderCount() == 0) {
                return "No sell orders available";
            }
            Order bestSell = book.peekBestSell();
            if (bestSell != null && order.getPrice() < bestSell.getPrice()) {
                return String.format("Buy price (%.2f) below lowest sell price (%.2f)",
                        order.getPrice(), bestSell.getPrice());
            }
        } else {
            if (book.buyOrderCount() == 0) {
                return "No buy orders available";
            }
            Order bestBuy = book.peekBestBuy();
            if (bestBuy != null && order.getPrice() > bestBuy.getPrice()) {
                return String.format("Sell price (%.2f) above highest buy price (%.2f)",
                        order.getPrice(), bestBuy.getPrice());
            }
        }

        return "Waiting for matching counterparty";
    }

    /**
     * 3. Generate rejected orders report
     */
    private void generateRejectedOrdersReport(List<ValidationResult> rejectedOrders) throws IOException {
        String filePath = outputDirectory + "/rejected_orders.csv";

        String[] headers = {
                "OrderId", "TraderId", "TradeType", "OrderType", "Price",
                "Quantity", "CountryCode", "Status", "Timestamp", "RejectionReason", "ValidatorName"
        };

        List<String[]> rows = new ArrayList<>();

        for (ValidationResult result : rejectedOrders) {
            Order order = result.getOrder();

            rows.add(new String[]{
                    order.getOrderId(),
                    order.getTraderId(),
                    order.getTradeType().toString(),
                    order.getOrderType().toString(),
                    String.format("%.2f", order.getPrice()),
                    String.valueOf(order.getQuantity()),
                    order.getCountryCode(),
                    OrderStatus.REJECTED.toString(),
                    order.getTimestamp().format(TIMESTAMP_FORMAT),
                    CSVWriter.escapeCSV(result.getErrorMessage()),
                    result.getValidatorName()
            });
        }

        CSVWriter.writeCSV(filePath, headers, rows);

        log.info("Generated: rejected_orders.csv ({} orders)", rows.size());

    }

    /**
     * 4. Generate execution summary report
     */
    private void generateExecutionSummaryReport(ProcessingResult result) throws IOException {
        String filePath = outputDirectory + "/execution_summary.csv";

        String[] headers = {"Metric", "Value"};
        List<String[]> rows = new ArrayList<>();

        // Basic counts
        int totalOrders = result.getValidOrders().size() + result.getRejectedOrders().size();
        int validOrders = result.getValidOrders().size();
        int rejectedOrders = result.getRejectedOrders().size();
        int executedTrades = result.getExecutedTrades().size();
        int unmatchedOrders = result.getBookManager().getTotalOrderCount();

        // Calculate matched orders more accurately
        // Count orders that are either FILLED or PARTIALLY_FILLED
        int matchedOrders = 0;
        Set<String> processedOrderIds = new HashSet<>();

        // Count from executed trades (unique order IDs)
        for (Trade trade : result.getExecutedTrades()) {
            processedOrderIds.add(trade.getBuyOrderId());
            processedOrderIds.add(trade.getSellOrderId());
        }
        matchedOrders = processedOrderIds.size();

        // Calculate total values
        double totalTradeValue = result.getExecutedTrades().stream()
                .mapToDouble(Trade::getTradeValue)
                .sum();

        double totalExecutedQuantity = result.getExecutedTrades().stream()
                .mapToDouble(Trade::getExecutedQuantity)
                .sum();

        // Add summary metrics
        rows.add(new String[]{"Execution Timestamp", LocalDateTime.now().format(TIMESTAMP_FORMAT)});
        rows.add(new String[]{"", ""});

        rows.add(new String[]{"ORDER STATISTICS", ""});
        rows.add(new String[]{"Total Orders Submitted", String.valueOf(totalOrders)});
        rows.add(new String[]{"Valid Orders", String.valueOf(validOrders)});
        rows.add(new String[]{"Rejected Orders", String.valueOf(rejectedOrders)});
        rows.add(new String[]{"Rejection Rate", String.format("%.2f%%", (rejectedOrders * 100.0 / totalOrders))});
        rows.add(new String[]{"", ""});

        rows.add(new String[]{"MATCHING STATISTICS", ""});
        rows.add(new String[]{"Total Trades Executed", String.valueOf(executedTrades)});
        rows.add(new String[]{"Orders Matched (Fully/Partially)", String.valueOf(matchedOrders)});
        rows.add(new String[]{"Orders Unmatched", String.valueOf(unmatchedOrders)});
        rows.add(new String[]{"Match Rate", String.format("%.2f%%", (matchedOrders * 100.0 / validOrders))});
        rows.add(new String[]{"", ""});

        rows.add(new String[]{"TRADE VALUE STATISTICS", ""});
        rows.add(new String[]{"Total Trade Value", String.format("$%.2f", totalTradeValue)});
        rows.add(new String[]{"Total Quantity Executed", String.format("%.0f", totalExecutedQuantity)});
        rows.add(new String[]{"Average Trade Value",
                String.format("$%.2f", executedTrades > 0 ? totalTradeValue / executedTrades : 0)});
        rows.add(new String[]{"", ""});

        // Breakdown by trade type
        rows.add(new String[]{"BREAKDOWN BY TRADE TYPE", ""});

        Map<TradeType, List<Trade>> tradesByType = result.getExecutedTrades().stream()
                .collect(Collectors.groupingBy(Trade::getTradeType));

        // Count orders by trade type from valid orders
        Map<TradeType, Long> ordersByType = result.getValidOrders().stream()
                .collect(Collectors.groupingBy(Order::getTradeType, Collectors.counting()));

        for (TradeType type : TradeType.values()) {
            List<Trade> trades = tradesByType.getOrDefault(type, new ArrayList<>());
            double typeValue = trades.stream().mapToDouble(Trade::getTradeValue).sum();
            int unmatchedCount = result.getBookManager().getOrderBook(type).size();

            // Calculate matched orders for this type
            Set<String> matchedOrderIdsForType = new HashSet<>();
            for (Trade trade : trades) {
                matchedOrderIdsForType.add(trade.getBuyOrderId());
                matchedOrderIdsForType.add(trade.getSellOrderId());
            }
            int matchedCountForType = matchedOrderIdsForType.size();

            long totalOrdersForType = ordersByType.getOrDefault(type, 0L);
            double matchPercentage = totalOrdersForType > 0 ?
                    (matchedCountForType * 100.0 / totalOrdersForType) : 0;

            rows.add(new String[]{type + " - Total Orders", String.valueOf(totalOrdersForType)});
            rows.add(new String[]{type + " - Matched Orders",
                    String.format("%d (%.2f%%)", matchedCountForType, matchPercentage)});
            rows.add(new String[]{type + " - Unmatched Orders", String.valueOf(unmatchedCount)});
            rows.add(new String[]{type + " - Trades Executed", String.valueOf(trades.size())});
            rows.add(new String[]{type + " - Total Trade Value", String.format("$%.2f", typeValue)});
            rows.add(new String[]{"", ""});
        }

        // Rejection reasons breakdown
        rows.add(new String[]{"REJECTION REASONS", ""});
        Map<String, Long> rejectionReasons = result.getRejectedOrders().stream()
                .collect(Collectors.groupingBy(ValidationResult::getValidatorName, Collectors.counting()));

        rejectionReasons.forEach((validator, count) -> {
            rows.add(new String[]{validator, String.valueOf(count)});
        });

        CSVWriter.writeCSV(filePath, headers, rows);
       log.info(" Generated: execution_summary.csv");
    }
}
