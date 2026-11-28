package bank.application;

import bank.domain.BankAccount;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class BankSimulation {
    public static final double INITIAL_TOTAL = 500_000.0;

    private final List<BankAccount> accounts;
    private final TransferService transferService;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean inconsistentStateDetected = new AtomicBoolean(false);
    private final AtomicLong successfulTransfers = new AtomicLong();
    private final AtomicLong failedTransfers = new AtomicLong();
    private final AtomicLong totalAttempts = new AtomicLong();
    private double initialTotal;
    private double finalTotal;

    public BankSimulation(List<BankAccount> accounts, TransferService transferService) {
        if (accounts == null || accounts.size() < 5) {
            throw new IllegalArgumentException("At least 5 accounts required");
        }
        if (transferService == null) {
            throw new IllegalArgumentException("Transfer service must not be null");
        }
        this.accounts = List.copyOf(accounts);
        this.transferService = transferService;
    }

    public void run() throws InterruptedException {
        initialTotal = computeTotal();
        System.out.println("INITIAL_TOTAL=" + initialTotal);

        Thread[] clients = new Thread[5];
        for (int i = 0; i < clients.length; i++) {
            clients[i] = new Thread(new ClientTask(), "client-" + (i + 1));
        }
        Thread auditor = new Thread(new AuditorTask(), "auditor");
        Thread fraud = new Thread(new FraudMonitorTask(), "fraud-monitor");
        Thread stats = new Thread(new StatisticsTask(), "statistics");

        for (Thread t : clients) {
            t.start();
        }
        auditor.start();
        fraud.start();
        stats.start();

        Thread.sleep(3000);
        running.set(false);

        // Wait for client threads to finish their current iteration and exit
        for (Thread t : clients) {
            try {
                t.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        // Cancel and wait for periodic tasks
        auditor.interrupt();
        fraud.interrupt();
        stats.interrupt();

        try {
            auditor.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        try {
            fraud.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        try {
            stats.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Final report
        finalTotal = computeTotal();
        printFinalBalances();
        System.out.println();
        System.out.println("=== FINAL REPORT ===");
        System.out.println("Initial total: " + (long) initialTotal);
        System.out.println("Final total: " + (long) finalTotal);
        System.out.println("Successful transfers: " + successfulTransfers.get());
        System.out.println("Failed transfers: " + failedTransfers.get());
        System.out.println("Bank invariant: " + (Math.abs(initialTotal - finalTotal) < 0.0001 ? "OK" : "BROKEN"));
        System.out.println("All workers stopped.");
    }

    public double getInitialTotal() {
        return initialTotal;
    }

    public double getFinalTotal() {
        return finalTotal;
    }

    public boolean isInconsistentStateDetected() {
        return inconsistentStateDetected.get();
    }

    public long getSuccessfulTransfers() {
        return successfulTransfers.get();
    }

    public long getFailedTransfers() {
        return failedTransfers.get();
    }

    public long getTotalAttempts() {
        return totalAttempts.get();
    }

    public void printFinalBalances() {
        System.out.println("Final balances:");
        for (BankAccount account : accounts) {
            System.out.println(account.getId().value() + " (" + account.getOwner() + "): " + account.getBalance());
        }
        System.out.println("Total: " + computeTotal());
        System.out.println("Successful transfers: " + successfulTransfers.get());
        System.out.println("Failed transfers: " + failedTransfers.get());
        System.out.println("Total attempts: " + totalAttempts.get());
        System.out.println("successfulTransfers + failedTransfers == totalAttempts: "
                + (successfulTransfers.get() + failedTransfers.get() == totalAttempts.get()));
    }

    private double computeTotal() {
        double total = 0.0;
        for (BankAccount account : accounts) {
            total += account.getBalance();
        }
        return total;
    }

    private double totalBalanceSnapshot() {
        BankAccount[] snapshot = accounts.toArray(new BankAccount[0]);
        Arrays.sort(snapshot, Comparator.comparing(a -> a.getId().value()));
        return sumWithLocks(snapshot, 0);
    }

    private double sumWithLocks(BankAccount[] snapshot, int index) {
        if (index == snapshot.length) {
            double total = 0.0;
            for (BankAccount account : snapshot) {
                total += account.getBalance();
            }
            return total;
        }
        synchronized (snapshot[index]) {
            return sumWithLocks(snapshot, index + 1);
        }
    }

    private class ClientTask implements Runnable {
        private final java.util.Random random = new java.util.Random();

        @Override
        public void run() {
            while (running.get()) {
                BankAccount from = accounts.get(random.nextInt(accounts.size()));
                BankAccount to = accounts.get(random.nextInt(accounts.size()));
                if (from == to) {
                    continue;
                }
                double amount = 1 + random.nextInt(1000);
                totalAttempts.incrementAndGet();
                try {
                    transferService.transfer(from, to, amount);
                    successfulTransfers.incrementAndGet();
                } catch (RuntimeException ignored) {
                    failedTransfers.incrementAndGet();
                }
            }
        }
    }

    private class AuditorTask implements Runnable {
        @Override
        public void run() {
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                double total = totalBalanceSnapshot();
                if (Math.abs(total - initialTotal) < 0.0001) {
                    System.out.println("[MONITOR] total=" + (long) total + " OK");
                } else {
                    inconsistentStateDetected.set(true);
                    System.out.println("[MONITOR] total=" + (long) total + " ERROR");
                }
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private class FraudMonitorTask implements Runnable {
        @Override
        public void run() {
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                for (BankAccount account : accounts) {
                    if (account.getBalance() < 0) {
                        inconsistentStateDetected.set(true);
                    }
                }
                try {
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private class StatisticsTask implements Runnable {
        @Override
        public void run() {
            long lastAttempts = 0;
            long lastTimeNanos = System.nanoTime();
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                long now = System.nanoTime();
                long attempts = totalAttempts.get();
                long success = successfulTransfers.get();
                long failed = failedTransfers.get();
                long deltaAttempts = attempts - lastAttempts;
                long deltaNanos = now - lastTimeNanos;
                long opsPerSec = deltaNanos > 0 ? (deltaAttempts * 1_000_000_000L) / deltaNanos : 0;
                System.out.println("[STATISTICS]");
                System.out.println("success = " + success);
                System.out.println("failed = " + failed);
                System.out.println("operations/sec ~= " + opsPerSec);
                lastAttempts = attempts;
                lastTimeNanos = now;
            }
        }
    }
}
