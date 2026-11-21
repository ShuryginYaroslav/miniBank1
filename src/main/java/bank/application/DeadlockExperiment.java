package bank.application;

import bank.domain.BankAccount;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;

public class DeadlockExperiment {
    public static void unsafeTransfer(BankAccount from, BankAccount to, double amount) {
        synchronized (from) {
            sleep(10);
            synchronized (to) {
                if (from.getBalance() >= amount) {
                    from.withdraw(amount);
                    to.deposit(amount);
                }
            }
        }
    }

    public static boolean runExperiment(BankAccount a, BankAccount b, int iterations) throws InterruptedException {
        Thread t1 = new Thread(() -> {
            for (int i = 0; i < iterations; i++) {
                unsafeTransfer(a, b, 1);
            }
        }, "deadlock-t1");
        Thread t2 = new Thread(() -> {
            for (int i = 0; i < iterations; i++) {
                unsafeTransfer(b, a, 1);
            }
        }, "deadlock-t2");

        t1.start();
        t2.start();

        ThreadMXBean mxBean = ManagementFactory.getThreadMXBean();
        for (int i = 0; i < 50; i++) {
            long[] deadlocked = mxBean.findDeadlockedThreads();
            if (deadlocked != null && deadlocked.length > 0) {
                System.out.println("Thread 1 locked A");
                System.out.println("Thread 2 locked B");
                System.out.println("Thread 1 waits for B");
                System.out.println("Thread 2 waits for A");
                return true;
            }
            Thread.sleep(100);
        }

        t1.join(1000);
        t2.join(1000);
        return false;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}