import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import trading.engine.matching.OrderBook;
import trading.engine.matching.OrderBookManager;
import trading.engine.model.Order;
import trading.engine.model.TradeType;
import trading.engine.util.ConcurrentOrderSubmitter;
import trading.engine.util.ConcurrentSubmissionResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Concurrency Tests")
public class ConcurrencyTest {

    @Test
    @DisplayName("Should handle 100 concurrent order submissions safely")
    void testConcurrentOrderSubmission() {
        // Arrange
        OrderBookManager manager = new OrderBookManager();
        List<Order> orders = new ArrayList<>();

        // Create 1000 unique orders
        for (int i = 0; i < 1000; i++) {
            orders.add(TestOrderBuilder.newOrder()
                    .buy()
                    .equity()
                    .price(100.0 + i)
                    .quantity(10)
                    .build());
        }

        // Act - Submit with 100 threads
        ConcurrentSubmissionResult result =
                ConcurrentOrderSubmitter.submitOrdersConcurrently(manager, orders, 100);

        // Assert
        assertEquals(1000, result.getSuccessCount(),
                "All orders should be added successfully");
        assertEquals(0, result.getFailureCount());
        assertEquals(1000, manager.getTotalOrderCount());
    }

    @Test
    @DisplayName("Should prevent duplicate orders under concurrent submission")
    void testNoDuplicatesUnderConcurrency() {
        // Arrange
        OrderBookManager manager = new OrderBookManager();
        List<Order> orders = new ArrayList<>();

        // Create same order 100 times (duplicate IDs)
        Order sameOrder = TestOrderBuilder.newOrder()
                .buy()
                .equity()
                .build();

        for (int i = 0; i < 100; i++) {
            orders.add(sameOrder);
        }

        // Act
        ConcurrentSubmissionResult result =
                ConcurrentOrderSubmitter.submitOrdersConcurrently(manager, orders, 100);

        // Assert - Only 1 should succeed, rest should fail (duplicates)
        assertEquals(1, result.getSuccessCount(),
                "Only first submission should succeed");
        assertEquals(99, result.getFailureCount(),
                "Other 99 should fail as duplicates");
        assertEquals(1, manager.getTotalOrderCount());
    }

    @Test
    @DisplayName("Should maintain order book consistency under concurrent access")
    void testOrderBookConsistency() throws Exception {
        // Arrange
        OrderBook orderBook = new OrderBook(TradeType.EQUITY);
        ExecutorService executor = Executors.newFixedThreadPool(50);
        CountDownLatch latch = new CountDownLatch(500);
        AtomicInteger successCount = new AtomicInteger(0);

        // Act - 500 threads adding orders concurrently
        for (int i = 0; i < 500; i++) {
            final int orderId = i;
            executor.submit(() -> {
                try {
                    Order order = TestOrderBuilder.newOrder()
                            .buy()
                            .price(100.0 + orderId)
                            .build();
                    orderBook.addOrder(order);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // Ignore
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        // Assert
        assertEquals(500, successCount.get());
        assertEquals(500, orderBook.buyOrderCount());

        // Verify order book integrity
        List<Order> orders = orderBook.getBuyOrders();
        assertEquals(500, orders.size());

        // All order IDs should be unique
        Set<String> uniqueIds = orders.stream()
                .map(Order::getOrderId)
                .collect(Collectors.toSet());
        assertEquals(500, uniqueIds.size(), "All order IDs should be unique");
    }

    @RepeatedTest(5)
    @DisplayName("Should maintain thread safety across multiple runs")
    void testThreadSafetyRepeated() {
        OrderBookManager manager = new OrderBookManager();
        List<Order> orders = new ArrayList<>();

        for (int i = 0; i < 200; i++) {
            orders.add(TestOrderBuilder.newOrder()
                    .buy()
                    .equity()
                    .build());
        }

        ConcurrentSubmissionResult result =
                ConcurrentOrderSubmitter.submitOrdersConcurrently(manager, orders, 100);

        assertEquals(200, result.getSuccessCount());
        assertEquals(200, manager.getTotalOrderCount());
    }
}
