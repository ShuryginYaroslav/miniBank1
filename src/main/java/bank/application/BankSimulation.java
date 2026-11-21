package bank.application;

import bank.domain.BankAccount;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class BankSimulation {
    public static final double INITIAL_TOTAL = 500_000.0;

    private final List<BankAccount> accounts;
    private final TransferService transferService;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean inconsistentStateDetected = new AtomicBoolean(false);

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
        Thread[] clients = new Thread[3];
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
        fraud.interrupt();

        for (Thread t : clients) {
            t.join();
        }
        auditor.join();
        fraud.join();
        stats.join();
    }

    public boolean isInconsistentStateDetected() {
        return inconsistentStateDetected.get();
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
                try {
                    transferService.transfer(from, to, amount);
                } catch (RuntimeException ignored) {
                }
            }
        }
    }

    private class AuditorTask implements Runnable {
        @Override
        public void run() {
            while (running.get()) {
                double total = totalBalanceSnapshot();
                if (Math.abs(total - INITIAL_TOTAL) > 0.0001) {
                    inconsistentStateDetected.set(true);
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
            while (running.get()) {
                double total = 0.0;
                for (BankAccount account : accounts) {
                    total += account.getBalance();
                }
                try {
                    Thread.sleep(300);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}