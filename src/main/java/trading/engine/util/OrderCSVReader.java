package trading.engine.util;



import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import trading.engine.model.Order;
import trading.engine.model.OrderType;
import trading.engine.model.TradeType;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Expected CSV format: orderId, traderId, tradeType, orderType, price, quantity, countryCode, timestamp
 */
public class OrderCSVReader {

    private static final Logger log = LoggerFactory.getLogger(OrderCSVReader.class);

    private static final String DELIMITER = ",";

    private static final int EXPECTED_COLUMNS = 8;

    public static List<Order> readOrders(String filePath) throws IOException {
        List<Order> orders = new ArrayList<>();
        int lineNumber = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;

            while ((line = br.readLine()) != null) {

                lineNumber++;

                // Skip empty lines
                if (line.trim().isEmpty()) {
                    continue;
                }

                // Skip header line (if contains column names)
                if (lineNumber == 1 && isHeaderLine(line)) {
                    continue;
                }

                try {
                    Order order = parseLine(line, lineNumber);
                    if (order != null) {
                        orders.add(order);
                    }
                } catch (Exception e) {
                    log.error("Warning: Skipping line {} due to error: {}", lineNumber, e.getMessage());


                }
            }
        }

        log.info("Successfully parsed {} orders from {}", orders.size(), filePath);

        return orders;
    }

    /**
     * Check if line is a header line
     */
    private static boolean isHeaderLine(String line) {
        String lowerLine = line.toLowerCase();
        return lowerLine.contains("orderid") ||
                lowerLine.contains("traderid") ||
                lowerLine.contains("tradetype");
    }

    /**
     * Parse a single CSV line into an Order object
     */
    private static Order parseLine(String line, int lineNumber) {
        String[] columns = line.split(DELIMITER, -1); // -1 to keep trailing empty strings

        // Validate column count
        if (columns.length < EXPECTED_COLUMNS) {
            throw new IllegalArgumentException(
                    "Line " + lineNumber + ": Expected " + EXPECTED_COLUMNS +
                            " columns, found " + columns.length
            );
        }

        try {
            // Parse each field with trimming
            String orderId = columns[0].trim();
            String traderId = columns[1].trim();
            String tradeTypeStr = columns[2].trim().toUpperCase();
            String orderTypeStr = columns[3].trim().toUpperCase();
            String priceStr = columns[4].trim();
            String quantityStr = columns[5].trim();
            String countryCode = columns[6].trim().toUpperCase();
            String timestampStr = columns[7].trim();

            // Convert types
            TradeType tradeType = parseTradeType(tradeTypeStr, lineNumber);
            OrderType orderType = parseOrderType(orderTypeStr, lineNumber);
            double price = parseDouble(priceStr, "price", lineNumber);
            int quantity = parseInt(quantityStr, "quantity", lineNumber);
            LocalDateTime timestamp = parseTimestamp(timestampStr, lineNumber);

            // Build order using builder pattern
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

        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Line " + lineNumber + ": Error parsing order - " + e.getMessage(), e
            );
        }
    }

    /**
     * Parse TradeType enum
     */
    private static TradeType parseTradeType(String value, int lineNumber) {
        try {
            return TradeType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Line " + lineNumber + ": Invalid trade type '" + value +
                            "'. Valid values: EQUITY, FOREX, CRYPTO"
            );
        }
    }

    /**
     * Parse OrderType enum
     */
    private static OrderType parseOrderType(String value, int lineNumber) {
        try {
            return OrderType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Line " + lineNumber + ": Invalid order type '" + value +
                            "'. Valid values: BUY, SELL"
            );
        }
    }

    /**
     * Parse double value
     */
    private static double parseDouble(String value, String fieldName, int lineNumber) {
        try {
            double result = Double.parseDouble(value);


            return result;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Line " + lineNumber + ": Invalid " + fieldName + " value: " + value
            );
        }
    }

    /**
     * Parse integer value
     */
    private static int parseInt(String value, String fieldName, int lineNumber) {
        try {
            int result = Integer.parseInt(value);
            return result;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Line " + lineNumber + ": Invalid " + fieldName + " value: " + value
            );
        }
    }

    /**
     * Parse timestamp using DateTimeUtil
     */
    private static LocalDateTime parseTimestamp(String value, int lineNumber) {
        try {
            return DateTimeUtil.parseTimestamp(value);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Line " + lineNumber + ": Invalid timestamp format: " + value
            );
        }
    }

    /**
     * Read both buy and sell orders from separate files
     */
    public static class BulkOrderReader {
        private List<Order> allOrders;
        private List<Order> buyOrders;
        private List<Order> sellOrders;
        private List<String> errors;

        public BulkOrderReader() {
            this.allOrders = new ArrayList<>();
            this.buyOrders = new ArrayList<>();
            this.sellOrders = new ArrayList<>();
            this.errors = new ArrayList<>();
        }

        /**
         * Read orders from both buyer and seller CSV files
         */
        public void readBothFiles(String buyersFilePath, String sellersFilePath) {
            log.info("Starting to read order files...");

            // Read buyers
            try {
                List<Order> buyers = OrderCSVReader.readOrders(buyersFilePath);
                buyOrders.addAll(buyers);
                allOrders.addAll(buyers);
                log.info("Loaded {} buy orders", buyers.size());

            } catch (IOException e) {
                String error = "Failed to read buyers file: " + e.getMessage();
                errors.add(error);
                log.error(" {}", error);
            }

            // Read sellers
            try {
                List<Order> sellers = OrderCSVReader.readOrders(sellersFilePath);
                sellOrders.addAll(sellers);
                allOrders.addAll(sellers);
                log.info("Loaded {} sell orders", sellers.size());
            } catch (IOException e) {
                String error = "Failed to read sellers file: " + e.getMessage();
                errors.add(error);
                log.error(" {}", error);
            }

            log.info("Total orders loaded: {}", allOrders.size());
            log.info("Buy orders: {}", buyOrders.size());
            log.info("Sell orders: {}", sellOrders.size());
        }

        public List<Order> getAllOrders() {
            return new ArrayList<>(allOrders);
        }

        public List<Order> getBuyOrders() {
            return new ArrayList<>(buyOrders);
        }

        public List<Order> getSellOrders() {
            return new ArrayList<>(sellOrders);
        }

        public List<String> getErrors() {
            return new ArrayList<>(errors);
        }

        public boolean hasErrors() {
            return !errors.isEmpty();
        }
    }
}
