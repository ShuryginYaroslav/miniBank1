package bank.application;

import bank.domain.InsufficientFundsException;
import bank.domain.InvalidAmountException;
import bank.domain.TransferLimitExceededException;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

public class TransferDispatcher {
    private final BankService bankService;
    private final ExecutorService executorService;
    private final AtomicInteger receivedRequests = new AtomicInteger();
    private final AtomicInteger passedToExecutor = new AtomicInteger();
    private final AtomicInteger overloadRejections = new AtomicInteger();
    private final int logFirstTasks;

    public TransferDispatcher(BankService bankService, ExecutorService executorService) {
        this(bankService, executorService, 5);
    }

    public TransferDispatcher(BankService bankService, ExecutorService executorService, int logFirstTasks) {
        this.bankService = Objects.requireNonNull(bankService, "bankService");
        this.executorService = Objects.requireNonNull(executorService, "executorService");
        this.logFirstTasks = Math.max(0, logFirstTasks);
    }

    public Future<TransferResult> submit(TransferRequest request) {
        Objects.requireNonNull(request, "request");
        int received = receivedRequests.incrementAndGet();
        try {
            Future<TransferResult> future = executorService.submit(() -> process(request, received));
            passedToExecutor.incrementAndGet();
            return future;
        } catch (RejectedExecutionException e) {
            overloadRejections.incrementAndGet();
            return java.util.concurrent.CompletableFuture.completedFuture(
                    new TransferResult(request.id(), TransferStatus.REJECTED, "Executor overload: " + e.getMessage()));
        }
    }

    private TransferResult process(TransferRequest request, int receivedOrder) {
        if (receivedOrder <= logFirstTasks) {
            System.out.println("[DISPATCH] request=" + request.id() + " worker=" + Thread.currentThread().getName());
        }
        try {
            bankService.transfer(request.from(), request.to(), request.amount());
            return new TransferResult(request.id(), TransferStatus.SUCCESS, "OK");
        } catch (InvalidAmountException | InsufficientFundsException | TransferLimitExceededException
                 | IllegalArgumentException | IllegalStateException e) {
            return new TransferResult(request.id(), TransferStatus.REJECTED, e.getMessage());
        } catch (RuntimeException e) {
            return new TransferResult(request.id(), TransferStatus.ERROR, e.toString());
        }
    }

    public int getReceivedRequests() {
        return receivedRequests.get();
    }

    public int getPassedToExecutor() {
        return passedToExecutor.get();
    }

    public int getOverloadRejections() {
        return overloadRejections.get();
    }
}