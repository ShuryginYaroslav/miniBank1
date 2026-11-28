package bank.application;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class TransferResultCollector {
    private TransferResultCollector() {
    }

    public static TransferResult collect(Future<TransferResult> future, long requestId) {
        try {
            TransferResult result = future.get();
            return result != null ? result : new TransferResult(requestId, TransferStatus.ERROR, "Null result");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            return new TransferResult(requestId, TransferStatus.ERROR, "ExecutionException: " + cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new TransferResult(requestId, TransferStatus.ERROR, "Interrupted while waiting for result");
        } catch (RuntimeException e) {
            return new TransferResult(requestId, TransferStatus.ERROR, "Unexpected error: " + e);
        }
    }

    public static TransferResult collect(Future<TransferResult> future, long requestId, long timeout, TimeUnit unit) {
        try {
            TransferResult result = future.get(timeout, unit);
            return result != null ? result : new TransferResult(requestId, TransferStatus.ERROR, "Null result");
        } catch (TimeoutException e) {
            future.cancel(true);
            return new TransferResult(requestId, TransferStatus.ERROR, "Timeout after " + timeout + " " + unit);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            return new TransferResult(requestId, TransferStatus.ERROR, "ExecutionException: " + cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new TransferResult(requestId, TransferStatus.ERROR, "Interrupted while waiting for result");
        } catch (RuntimeException e) {
            return new TransferResult(requestId, TransferStatus.ERROR, "Unexpected error: " + e);
        }
    }
}