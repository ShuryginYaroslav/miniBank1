package bank.application;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

public final class FinalReportService {
    private record Part<T>(T value, String error) {
    }

    public CompletableFuture<FinalReport> buildAsync(Supplier<RequestStatistics> statisticsSupplier,
                                                     Supplier<BankStateSnapshot> bankStateSupplier,
                                                     Executor executor) {
        CompletableFuture<Part<RequestStatistics>> statistics = CompletableFuture
                .supplyAsync(statisticsSupplier, executor)
                .handle((value, error) -> error == null
                        ? new Part<>(value, null)
                        : new Part<>(null, "statistics: " + rootMessage(error)));

        CompletableFuture<Part<BankStateSnapshot>> bankState = CompletableFuture
                .supplyAsync(bankStateSupplier, executor)
                .handle((value, error) -> error == null
                        ? new Part<>(value, null)
                        : new Part<>(null, "bank-state: " + rootMessage(error)));

        return statistics.thenCombineAsync(bankState, (stats, bank) -> {
            List<String> errors = new ArrayList<>();
            if (stats.error() != null) {
                errors.add(stats.error());
            }
            if (bank.error() != null) {
                errors.add(bank.error());
            }
            boolean complete = stats.value() != null && bank.value() != null;
            return new FinalReport(complete, stats.value(), bank.value(), errors);
        }, executor);
    }

    public void print(FinalReport report, double initialTotal) {
        System.out.println();
        System.out.println("=== ASYNC FINAL REPORT ===");
        System.out.println("Report complete: " + (report.complete() ? "YES" : "NO (PARTIAL)"));

        System.out.println();
        System.out.println("[Request statistics]");
        RequestStatistics stats = report.statistics();
        if (stats == null) {
            System.out.println("UNAVAILABLE (" + report.errors().stream()
                    .filter(e -> e.startsWith("statistics:"))
                    .findFirst().orElse("unknown error") + ")");
        } else {
            System.out.println("Received: " + stats.received());
            System.out.println("Passed to executor: " + stats.passedToExecutor());
            System.out.println("Success: " + stats.success());
            System.out.println("Business rejected: " + stats.businessRejected());
            System.out.println("Technical errors: " + stats.technicalErrors());
            System.out.println("Overload rejections: " + stats.overloadRejected());
            System.out.println("Completed: " + stats.completed());
            System.out.println("Unique worker threads: " + stats.uniqueWorkers());
            System.out.println("Duration ms: " + stats.durationMs());
        }

        System.out.println();
        System.out.println("[Bank state]");
        BankStateSnapshot bank = report.bankState();
        if (bank == null) {
            System.out.println("UNAVAILABLE (" + report.errors().stream()
                    .filter(e -> e.startsWith("bank-state:"))
                    .findFirst().orElse("unknown error") + ")");
        } else {
            System.out.println("Accounts: " + bank.accountCount());
            System.out.println("Total balance: " + (long) bank.totalBalance());
            System.out.println("Bank invariant: "
                    + (Math.abs(initialTotal - bank.totalBalance()) < 0.0001 ? "OK" : "BROKEN"));
        }
    }

    private static String rootMessage(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getClass().getSimpleName() + ": " + root.getMessage();
    }
}