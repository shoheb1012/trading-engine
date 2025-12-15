package trading.engine.util;

public class ConcurrentSubmissionResult {
    private final int successCount;
    private final int failureCount;
    private final long executionTimeMs;
    private final int threadCount;

    public ConcurrentSubmissionResult(int successCount, int failureCount,
                                      long executionTimeMs, int threadCount) {
        this.successCount = successCount;
        this.failureCount = failureCount;
        this.executionTimeMs = executionTimeMs;
        this.threadCount = threadCount;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailureCount() {
        return failureCount;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public int getThreadCount() {
        return threadCount;
    }

    public int getTotalOrders() {
        return successCount + failureCount;
    }

    public double getSuccessRate() {
        return getTotalOrders() > 0 ? (successCount * 100.0 / getTotalOrders()) : 0;
    }

    @Override
    public String toString() {
        return String.format(
                "Concurrent Submission: %d orders, %d threads, %dms (Success: %d, Failed: %d)",
                getTotalOrders(), threadCount, executionTimeMs, successCount, failureCount
        );
    }
}

