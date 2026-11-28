package bank.application;

import bank.adapters.InMemoryAccountRepository;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.ports.NotificationService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class TransferLoadRunner {
    public static final int DEFAULT_REQUESTS = 1000;
    public static final int DEFAULT_FIXED_POOL_SIZE = 4;
    public static final long DEFAULT_DELAY_MS = 1;

    public record LoadResult(
            ExecutionMode mode,
            int requests,
            int received,
            int passed,
            int overloadRejected,
            int success,
            int rejected,
            int error,
            int uniqueWorkers,
            long durationMs,
            int maxQueueSize,
            double initialTotal,
            double finalTotal
    ) {
        public boolean invariantOk() {
            return Math.abs(initialTotal - finalTotal) < 0.0001;
        }
    }

    public LoadResult run(ExecutionMode mode) throws Exception {
        return run(mode, DEFAULT_REQUESTS, DEFAULT_FIXED_POOL_SIZE, DEFAULT_DELAY_MS);
    }

    public LoadResult run(ExecutionMode mode, int requestCount, int fixedPoolSize, long delayMs) throws Exception {
        return run(mode, requestCount, fixedPoolSize, delayMs, true);
    }

    public LoadResult run(ExecutionMode mode, int requestCount, int fixedPoolSize, long delayMs, boolean enableMonitor) throws Exception {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        for (BankAccount account : createAccounts()) {
            repository.save(account);
        }
        BankService bankService = new BankService(repository, new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        }));
        double initialTotal = bankService.totalBalance();

        ExecutorService executor = createExecutor(mode, fixedPoolSize);
        TransferDispatcher dispatcher = new TransferDispatcher(bankService, executor, 5, delayMs);

        AtomicBoolean sampling = new AtomicBoolean(true);
        AtomicInteger maxQueue = new AtomicInteger(0);
        Thread sampler = new Thread(() -> {
            while (sampling.get()) {
                if (executor instanceof ThreadPoolExecutor tpe) {
                    maxQueue.accumulateAndGet(tpe.getQueue().size(), Math::max);
                }
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, "queue-sampler");
        sampler.setDaemon(true);
        sampler.start();

        ScheduledExecutorService monitorScheduler = null;
        ScheduledFuture<?> monitorTask = null;
        if (enableMonitor) {
            monitorScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "transfer-monitor");
                t.setDaemon(true);
                return t;
            });
            final BankService monitoredService = bankService;
            final TransferDispatcher monitoredDispatcher = dispatcher;
            final double expectedTotal = initialTotal;
            monitorTask = monitorScheduler.scheduleWithFixedDelay(() -> {
                try {
                    int received = monitoredDispatcher.getReceivedRequests();
                    int completed = monitoredDispatcher.getCompletedRequests();
                    int pending = monitoredDispatcher.getPassedToExecutor() - completed;
                    double consistentTotal = monitoredService.consistentTotalBalance();
                    boolean invariantOk = Math.abs(expectedTotal - consistentTotal) < 0.0001;
                    System.out.println("[MONITOR] received=" + received
                            + " completed=" + completed
                            + " pending=" + Math.max(0, pending)
                            + " consistentTotal=" + (long) consistentTotal
                            + " invariant=" + (invariantOk ? "OK" : "CHECK"));
                } catch (RuntimeException e) {
                    System.out.println("[MONITOR] error=" + e);
                }
            }, 1, 1, TimeUnit.SECONDS);
        }

        List<TransferRequest> requests = buildRequests(requestCount);
        List<Future<TransferResult>> futures = new ArrayList<>(requests.size());
        long start = System.nanoTime();
        for (TransferRequest request : requests) {
            futures.add(dispatcher.submit(request));
        }

        int success = 0;
        int businessRejected = 0;
        int overloadRejectedByResult = 0;
        int error = 0;
        for (int i = 0; i < futures.size(); i++) {
            TransferResult result = TransferResultCollector.collect(futures.get(i), requests.get(i).id(), 60, TimeUnit.SECONDS);
            if (result.status() == TransferStatus.SUCCESS) {
                success++;
            } else if (result.status() == TransferStatus.REJECTED) {
                if (result.message() != null && result.message().startsWith("Executor overload:")) {
                    overloadRejectedByResult++;
                } else {
                    businessRejected++;
                }
            } else if (result.status() == TransferStatus.ERROR) {
                error++;
            }
        }
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        if (monitorTask != null) {
            monitorTask.cancel(false);
        }
        if (monitorScheduler != null) {
            monitorScheduler.shutdown();
            if (!monitorScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                monitorScheduler.shutdownNow();
            }
        }

        sampling.set(false);
        sampler.interrupt();
        sampler.join(1000);

        executor.shutdown();
        if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }

        double finalTotal = bankService.consistentTotalBalance();
        System.out.println("[MONITOR] final-check after completion: consistentTotal=" + (long) finalTotal
                + " invariant=" + (Math.abs(initialTotal - finalTotal) < 0.0001 ? "OK" : "BROKEN"));

        final int statsReceived = dispatcher.getReceivedRequests();
        final int statsPassed = dispatcher.getPassedToExecutor();
        final int statsSuccess = success;
        final int statsBusinessRejected = businessRejected;
        final int statsTechnicalErrors = error;
        final int statsOverloadRejected = Math.max(dispatcher.getOverloadRejections(), overloadRejectedByResult);
        final int statsUniqueWorkers = dispatcher.getUniqueWorkerCount();
        final long statsDurationMs = durationMs;

        ExecutorService reportExecutor = Executors.newFixedThreadPool(2, r -> {
            Thread thread = new Thread(r, "final-report-worker");
            thread.setDaemon(true);
            return thread;
        });
        FinalReport report;
        try {
            FinalReportService reportService = new FinalReportService();
            report = reportService.buildAsync(
                    () -> new RequestStatistics(statsReceived, statsPassed, statsSuccess,
                            statsBusinessRejected, statsTechnicalErrors, statsOverloadRejected,
                            statsUniqueWorkers, statsDurationMs),
                    () -> new BankStateSnapshot(bankService.consistentTotalBalance(),
                            bankService.findAccounts(account -> true).size()),
                    reportExecutor
            ).join();
            reportService.print(report, initialTotal);
        } finally {
            reportExecutor.shutdown();
            if (!reportExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                reportExecutor.shutdownNow();
            }
        }

        return new LoadResult(mode, requestCount, dispatcher.getReceivedRequests(), dispatcher.getPassedToExecutor(),
                Math.max(dispatcher.getOverloadRejections(), overloadRejectedByResult), success, businessRejected, error, dispatcher.getUniqueWorkerCount(),
                durationMs, maxQueue.get(), initialTotal, finalTotal);
    }

    public List<TransferRequest> buildRequests(int count) {
        List<TransferRequest> requests = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            requests.add(createRequest(i));
        }
        return requests;
    }

    private static List<BankAccount> createAccounts() {
        return List.of(
                new DebitAccount(new AccountNumber("1000000001"), "A", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "B", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "C", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "D", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "E", 100_000)
        );
    }

    private static ExecutorService createExecutor(ExecutionMode mode, int fixedPoolSize) {
        return switch (mode) {
            case SINGLE -> new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
            case FIXED -> new ThreadPoolExecutor(fixedPoolSize, fixedPoolSize, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
            case CACHED -> new ThreadPoolExecutor(0, Integer.MAX_VALUE, 60L, TimeUnit.SECONDS, new SynchronousQueue<>());
            case OVERLOAD -> new ThreadPoolExecutor(2, 2, 0L, TimeUnit.MILLISECONDS,
                    new java.util.concurrent.ArrayBlockingQueue<>(20),
                    new ThreadPoolExecutor.AbortPolicy());
        };
    }

    private static TransferRequest createRequest(int i) {
        AccountNumber a = new AccountNumber("1000000001");
        AccountNumber b = new AccountNumber("1000000002");
        AccountNumber c = new AccountNumber("1000000003");
        AccountNumber d = new AccountNumber("1000000004");
        AccountNumber e = new AccountNumber("1000000005");
        AccountNumber missing = new AccountNumber("9999999999");

        return switch (i % 10) {
            case 0 -> new TransferRequest(i, a, b, 100);
            case 1 -> new TransferRequest(i, b, c, 200);
            case 2 -> new TransferRequest(i, c, d, 300);
            case 3 -> new TransferRequest(i, d, e, 400);
            case 4 -> new TransferRequest(i, e, a, 50);
            case 5 -> new TransferRequest(i, a, missing, 100); // unknown account
            case 6 -> new TransferRequest(i, a, b, -1); // invalid amount
            case 7 -> new TransferRequest(i, a, a, 100); // same account
            case 8 -> new TransferRequest(i, b, a, 100_000_000); // insufficient funds
            case 9 -> new TransferRequest(i, c, b, 1);
            default -> new TransferRequest(i, a, b, 1);
        };
    }
}