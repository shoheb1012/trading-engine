package trading.engine.matching;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import trading.engine.model.Order;
import trading.engine.model.Trade;
import trading.engine.model.TradeType;
import trading.engine.util.ConcurrentOrderSubmitter;
import trading.engine.util.ConcurrentSubmissionResult;
import trading.engine.validator.ValidationResult;
import trading.engine.validator.ValidationService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class OrderProcessor {

    private static final Logger log = LoggerFactory.getLogger(OrderProcessor.class);

    private final ValidationService validationService;
    private final OrderBookManager bookManager;
    private final Map<TradeType, MatchingEngine> matchingEngines;

    public OrderProcessor() {
        this.validationService = new ValidationService();
        this.bookManager = new OrderBookManager();
        this.matchingEngines = new HashMap<>();

        for (TradeType type : TradeType.values()) {
            OrderBook book = bookManager.getOrderBook(type);
            matchingEngines.put(type, new MatchingEngine(book));
        }
    }

    /**
     * Process list of orders and generate reports
     */
    public ProcessingResult processOrders(List<Order> orders) {

        log.info("PROCESSING {} ORDERS", orders.size());


        // Step 1: Validate
        log.info("Step 1: Validating orders...");
        List<ValidationResult> validationResults = validationService.validateAll(orders);

        List<Order> validOrders = validationResults.stream()
                .filter(ValidationResult::isValid)
                .map(ValidationResult::getOrder)
                .collect(Collectors.toList());

        List<ValidationResult> rejectedOrders = validationResults.stream()
                .filter(ValidationResult::isInvalid)
                .collect(Collectors.toList());

//        System.err.println(rejectedOrders);
        log.info("Valid: {}", validOrders.size());
        log.info("Rejected: {}", rejectedOrders.size());

        // Step 2: Add to order books (using concurrent submission)
        log.info("Step 2: Adding to order books (using  concurrent threads)...");
        ConcurrentSubmissionResult submissionResult =
                ConcurrentOrderSubmitter.submitOrdersConcurrently(bookManager, validOrders, 100);

        log.info("Successfully added: {}", submissionResult.getSuccessCount());
        log.info("Failed to add: {}", submissionResult.getFailureCount());
        log.info("Submission time: {}", submissionResult.getExecutionTimeMs() + "ms");
        bookManager.printSummary();
        // Step 3: Match orders
        log.info("Step 3: Matching orders...");
        List<Trade> allTrades = new ArrayList<>();

        for (TradeType type : TradeType.values()) {
            MatchingEngine engine = matchingEngines.get(type);
            List<Trade> trades = engine.matchOrders();
            allTrades.addAll(trades);

            if (!trades.isEmpty()) {
                log.info(" {}: {} trades", type, trades.size());
            }
        }

        log.info("Total trades: {}", allTrades.size());


        return new ProcessingResult(validOrders, rejectedOrders, allTrades, bookManager);
    }

    public MatchingEngine getMatchingEngine(TradeType tradeType) {
        return matchingEngines.get(tradeType);
    }

    public OrderBookManager getOrderBookManager() {
        return bookManager;
    }
}
