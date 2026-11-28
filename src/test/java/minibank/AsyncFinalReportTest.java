package minibank;

import bank.application.BankStateSnapshot;
import bank.application.FinalReport;
import bank.application.FinalReportService;
import bank.application.RequestStatistics;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class AsyncFinalReportTest {
    @Test
    void combinesStatisticsAndBankState() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2, r -> new Thread(r, "report-worker"));
        try {
            FinalReport report = new FinalReportService()
                    .buildAsync(
                            () -> new RequestStatistics(1_000, 1_000, 600, 400, 0, 0, 4, 123),
                            () -> new BankStateSnapshot(500_000.0, 5),
                            executor)
                    .get(5, TimeUnit.SECONDS);

            assertTrue(report.complete());
            assertEquals(1_000, report.statistics().received());
            assertEquals(600, report.statistics().success());
            assertEquals(400, report.statistics().businessRejected());
            assertEquals(1_000, report.statistics().completed());
            assertEquals(500_000.0, report.bankState().totalBalance(), 0.0001);
            assertEquals(5, report.bankState().accountCount());
            assertTrue(report.errors().isEmpty());
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void marksReportPartialWhenBankStateFails() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2, r -> new Thread(r, "report-worker"));
        try {
            FinalReport report = new FinalReportService()
                    .buildAsync(
                            () -> new RequestStatistics(10, 10, 7, 2, 1, 0, 2, 50),
                            () -> {
                                throw new IllegalStateException("bank state unavailable");
                            },
                            executor)
                    .get(5, TimeUnit.SECONDS);

            assertFalse(report.complete());
            assertNotNull(report.statistics());
            assertNull(report.bankState());
            assertTrue(report.errors().stream().anyMatch(e -> e.startsWith("bank-state:")));
            assertTrue(report.errors().stream().anyMatch(e -> e.contains("bank state unavailable")));
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void marksReportPartialWhenStatisticsFail() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2, r -> new Thread(r, "report-worker"));
        try {
            FinalReport report = new FinalReportService()
                    .buildAsync(
                            () -> {
                                throw new IllegalArgumentException("statistics unavailable");
                            },
                            () -> new BankStateSnapshot(500_000.0, 5),
                            executor)
                    .get(5, TimeUnit.SECONDS);

            assertFalse(report.complete());
            assertNull(report.statistics());
            assertNotNull(report.bankState());
            assertTrue(report.errors().stream().anyMatch(e -> e.startsWith("statistics:")));
            assertTrue(report.errors().stream().anyMatch(e -> e.contains("statistics unavailable")));
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
}