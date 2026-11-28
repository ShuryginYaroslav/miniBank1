package bank.application;

public record RequestStatistics(
        int received,
        int passedToExecutor,
        int success,
        int businessRejected,
        int technicalErrors,
        int overloadRejected,
        int uniqueWorkers,
        long durationMs
) {
    public int completed() {
        return success + businessRejected + technicalErrors + overloadRejected;
    }
}