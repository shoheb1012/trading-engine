package trading.engine;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import trading.engine.matching.OrderProcessor;
import trading.engine.matching.ProcessingResult;
import trading.engine.model.Order;
import trading.engine.service.ReportGenerator;
import trading.engine.util.OrderCSVReader;

public class TradingOrderMatchingEngine {

   private static final Logger log = LoggerFactory.getLogger(TradingOrderMatchingEngine.class);


    public static void main(String[] args) {


        try {
            // Step 1: Load orders
            log.info("Loading orders from CSV files...");

            OrderCSVReader.BulkOrderReader reader = new OrderCSVReader.BulkOrderReader();
            reader.readBothFiles("data/buy_orders.csv", "data/sell_orders (2).csv");


            List<Order> allOrders = reader.getAllOrders();
//            log.info("Loaded {} orders", allOrders.size());



            // Step 2: Process orders
            OrderProcessor processor = new OrderProcessor();
            ProcessingResult result = processor.processOrders(allOrders);

            // Step 3: Generate CSV reports
            ReportGenerator reportGenerator = new ReportGenerator("reports");
            reportGenerator.generateAllReports(result);

            // Step 4: Print detailed report to console
            result.printDetailedReport();

            log.info("Processing completed successfully");
            log.info("Check 'reports' folder for CSV files");


        } catch (Exception e) {
            log.error("Error: {}", e.getMessage());
            e.printStackTrace();
        }
    }


}
