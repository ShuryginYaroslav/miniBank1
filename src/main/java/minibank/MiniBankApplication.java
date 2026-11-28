package minibank;

import bank.application.BankSimulation;
import bank.application.ExecutionMode;
import bank.application.TransferLoadRunner;
import bank.application.TransferService;
import bank.application.VirtualThreadsExperiment;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.ports.NotificationService;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MiniBankApplication {
    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            runDispatcherMode(args);
            return;
        }

        // Stage 8: ensure proper shutdown so the process terminates
        // after the simulation completes, even if some tasks threw errors.
        // No System.exit() is used; after BankSimulation.run() joins all threads,
        // returning from main() allows the JVM to exit naturally.
        List<BankAccount> accounts = List.of(
                new DebitAccount(new AccountNumber("1000000001"), "Ivan", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "Anna", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "Petr", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "Maria", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "Alex", 100_000)
        );

        TransferService transferService = new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        });

        BankSimulation simulation = new BankSimulation(accounts, transferService);
        simulation.run();

        // After simulation completes, all non-daemon threads have been joined,
        // so the JVM can exit naturally.
        System.out.println("\nSimulation complete; JVM will now exit.");
    }

    private static void runDispatcherMode(String[] args) throws Exception {
        TransferLoadRunner runner = new TransferLoadRunner();
        String command = args[0].trim().toLowerCase();

        if ("all".equals(command)) {
            for (ExecutionMode mode : ExecutionMode.values()) {
                printResult(runner.run(mode));
            }
            return;
        }

        if ("monitor".equals(command)) {
            ExecutionMode mode = args.length > 1 ? ExecutionMode.valueOf(args[1].trim().toUpperCase()) : ExecutionMode.FIXED;
            int requests = args.length > 2 ? Integer.parseInt(args[2]) : 2000;
            int fixedPool = args.length > 3 ? Integer.parseInt(args[3]) : 4;
            long delayMs = args.length > 4 ? Long.parseLong(args[4]) : 10;
            printResult(runner.run(mode, requests, fixedPool, delayMs, true));
            return;
        }

        if ("virtual".equals(command) || "vt".equals(command)) {
            int tasks = args.length > 1 ? Integer.parseInt(args[1]) : VirtualThreadsExperiment.DEFAULT_TASKS;
            long blockingMs = args.length > 2 ? Long.parseLong(args[2]) : VirtualThreadsExperiment.DEFAULT_BLOCKING_MS;
            int fixedPool = args.length > 3 ? Integer.parseInt(args[3]) : VirtualThreadsExperiment.DEFAULT_FIXED_POOL_SIZE;
            VirtualThreadsExperiment experiment = new VirtualThreadsExperiment();
            experiment.print(experiment.run(tasks, blockingMs, fixedPool));
            return;
        }

        ExecutionMode mode = ExecutionMode.valueOf(command.toUpperCase());
        printResult(runner.run(mode));
    }

    private static void printResult(TransferLoadRunner.LoadResult result) {
        System.out.println();
        System.out.println("=== DISPATCHER RUN ===");
        System.out.println("Mode: " + result.mode());
        System.out.println("Requests: " + result.requests());
        System.out.println("Received: " + result.received());
        System.out.println("Passed to executor: " + result.passed());
        System.out.println("Success: " + result.success());
        System.out.println("Business rejected: " + result.rejected());
        System.out.println("Technical errors: " + result.error());
        System.out.println("Overload rejections: " + result.overloadRejected());
        System.out.println("Unique worker threads: " + result.uniqueWorkers());
        System.out.println("Duration ms: " + result.durationMs());
        System.out.println("Max observed queue size: " + result.maxQueueSize());
        System.out.println("Initial total: " + (long) result.initialTotal());
        System.out.println("Final total: " + (long) result.finalTotal());
        System.out.println("Invariant: " + (result.invariantOk() ? "OK" : "BROKEN"));
    }
}