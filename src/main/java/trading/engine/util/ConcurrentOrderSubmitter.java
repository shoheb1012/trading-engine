package trading.engine.util;



import trading.engine.matching.OrderBookManager;
import trading.engine.model.Order;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ConcurrentOrderSubmitter {


    public static ConcurrentSubmissionResult submitOrdersConcurrently(
            OrderBookManager bookManager,
            List<Order> orders,
            int threadCount) {

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(orders.size());

        long startTime = System.currentTimeMillis();

        List<Future<?>> futures = new ArrayList<>();
        // Submit all orders concurrently
        for (Order order : orders) {
            Future<?> future =  executor.submit(() -> {
                try {
                    bookManager.addOrder(order);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                    // Log error silently (avoid console spam)
                } finally {
                    latch.countDown();
                }
            });
            futures.add(future);
        }

        // Wait for all submissions to complete
        try {
            latch.await(60, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        executor.shutdown();
        for (Future<?> f : futures) {
            try {
                f.get(); // Wait until this task completes
            } catch (InterruptedException |ExecutionException e) {
                Thread.currentThread().interrupt();
            }
        }
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;

        return new ConcurrentSubmissionResult(
                successCount.get(),
                failureCount.get(),
                executionTime,
                threadCount
        );
    }
}
