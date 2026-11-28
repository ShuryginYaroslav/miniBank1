package bank.application;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Standalone experiment: the same number of small blocking-I/O tasks are executed
 * by a fixed thread pool and by a virtual-thread-per-task executor.
 * The experiment never touches bank accounts, so it cannot change the banking invariant.
 */
public final class VirtualThreadsExperiment {
    public static final int DEFAULT_TASKS = 2_000;
    public static final long DEFAULT_BLOCKING_MS = 20;
    public static final int DEFAULT_FIXED_POOL_SIZE = 16;

    public record ExperimentResult(
            String executor,
            int tasks,
            long blockingMs,
            int completedTasks,
            long elapsedMs
    ) {
        public boolean allCompleted() {
            return completedTasks == tasks;
        }
    }

    public record Comparison(ExperimentResult fixedPool, ExperimentResult virtualThreads) {
        public double speedup() {
            long virtualMs = Math.max(1, virtualThreads.elapsedMs());
            return (double) fixedPool.elapsedMs() / virtualMs;
        }
    }

    public Comparison run() throws Exception {
        return run(DEFAULT_TASKS, DEFAULT_BLOCKING_MS, DEFAULT_FIXED_POOL_SIZE);
    }

    public Comparison run(int tasks, long blockingMs, int fixedPoolSize) throws Exception {
        if (tasks <= 0) {
            throw new IllegalArgumentException("tasks must be positive");
        }
        if (blockingMs < 0) {
            throw new IllegalArgumentException("blockingMs must not be negative");
        }
        if (fixedPoolSize <= 0) {
            throw new IllegalArgumentException("fixedPoolSize must be positive");
        }

        ExperimentResult fixedPool = execute(
                "fixed-pool-" + fixedPoolSize,
                Executors.newFixedThreadPool(fixedPoolSize),
                tasks,
                blockingMs
        );
        ExperimentResult virtualThreads = execute(
                "virtual-thread-per-task",
                Executors.newVirtualThreadPerTaskExecutor(),
                tasks,
                blockingMs
        );
        return new Comparison(fixedPool, virtualThreads);
    }

    private static ExperimentResult execute(String executorName,
                                            ExecutorService executor,
                                            int tasks,
                                            long blockingMs) throws Exception {
        AtomicInteger completed = new AtomicInteger();
        long start = System.nanoTime();
        try {
            List<Future<?>> futures = new ArrayList<>(tasks);
            for (int i = 0; i < tasks; i++) {
                futures.add(executor.submit(() -> {
                    // Simulated blocking I/O: the thread is waiting, not computing.
                    Thread.sleep(blockingMs);
                    completed.incrementAndGet();
                    return null;
                }));
            }
            for (Future<?> future : futures) {
                future.get();
            }
        } finally {
            executor.shutdown();
            if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
                executor.shutdownNow();
            }
        }
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        return new ExperimentResult(executorName, tasks, blockingMs, completed.get(), elapsedMs);
    }

    public void print(Comparison comparison) {
        ExperimentResult fixed = comparison.fixedPool();
        ExperimentResult virtual = comparison.virtualThreads();

        System.out.println();
        System.out.println("=== VIRTUAL THREADS EXPERIMENT ===");
        System.out.println("Tasks: " + fixed.tasks()
                + ", simulated blocking I/O per task: " + fixed.blockingMs() + " ms");
        System.out.println("Fixed pool (" + fixed.executor() + "): "
                + fixed.elapsedMs() + " ms, completed "
                + fixed.completedTasks() + "/" + fixed.tasks());
        System.out.println("Virtual threads (one per task): "
                + virtual.elapsedMs() + " ms, completed "
                + virtual.completedTasks() + "/" + virtual.tasks());
        System.out.println("Speedup: " + String.format("%.1f", comparison.speedup()) + "x");
        System.out.println("Note: the gain comes from overlapping blocking waits, "
                + "not from faster CPU computations.");
        System.out.println("Banking invariant is untouched: the experiment does not access account state.");
    }
}
