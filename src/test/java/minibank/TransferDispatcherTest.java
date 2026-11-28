package minibank;

import bank.adapters.InMemoryAccountRepository;
import bank.application.BankService;
import bank.application.TransferDispatcher;
import bank.application.TransferRequest;
import bank.application.TransferResult;
import bank.application.TransferResultCollector;
import bank.application.TransferService;
import bank.application.TransferStatus;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.ports.NotificationService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class TransferDispatcherTest {
    @Test
    void dispatchesThousandRequestsWithPoolAndKeepsInvariant() throws Exception {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        List<BankAccount> accounts = List.of(
                new DebitAccount(new AccountNumber("1000000001"), "A", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "B", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "C", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "D", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "E", 100_000)
        );
        for (BankAccount account : accounts) {
            repository.save(account);
        }

        BankService bankService = new BankService(repository, new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        }));
        double initialTotal = bankService.totalBalance();

        ExecutorService executor = Executors.newFixedThreadPool(4);
        TransferDispatcher dispatcher = new TransferDispatcher(bankService, executor);

        List<Future<TransferResult>> futures = new ArrayList<>();
        for (int i = 1; i <= 1000; i++) {
            TransferRequest request = createRequest(i);
            futures.add(dispatcher.submit(request));
        }

        int success = 0;
        int rejected = 0;
        int error = 0;
        for (int i = 0; i < futures.size(); i++) {
            TransferResult result = TransferResultCollector.collect(futures.get(i), i + 1, 10, TimeUnit.SECONDS);
            assertNotNull(result);
            assertNotNull(result.status());
            if (result.status() == TransferStatus.SUCCESS) success++;
            else if (result.status() == TransferStatus.REJECTED) rejected++;
            else if (result.status() == TransferStatus.ERROR) error++;
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(1000, dispatcher.getReceivedRequests());
        assertEquals(1000, dispatcher.getPassedToExecutor());
        assertEquals(0, dispatcher.getOverloadRejections());
        assertEquals(1000, success + rejected + error);
        assertTrue(success > 0);
        assertTrue(rejected > 0);
        assertEquals(0, error);
        assertEquals(initialTotal, bankService.totalBalance(), 0.0001);
    }

    @Test
    void collectorHandlesExecutionException() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<TransferResult> future = executor.submit(() -> {
                throw new RuntimeException("boom");
            });

            TransferResult result = TransferResultCollector.collect(future, 42, 5, TimeUnit.SECONDS);

            assertEquals(42, result.requestId());
            assertEquals(TransferStatus.ERROR, result.status());
            assertTrue(result.message().contains("ExecutionException"));
            assertTrue(result.message().contains("boom"));
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void collectorHandlesTimeout() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<TransferResult> future = executor.submit(() -> {
                Thread.sleep(5_000);
                return new TransferResult(7, TransferStatus.SUCCESS, "late");
            });

            TransferResult result = TransferResultCollector.collect(future, 7, 100, TimeUnit.MILLISECONDS);

            assertEquals(7, result.requestId());
            assertEquals(TransferStatus.ERROR, result.status());
            assertTrue(result.message().contains("Timeout"));
            assertTrue(future.isCancelled() || future.isDone());
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private static TransferRequest createRequest(int i) {
        AccountNumber a = new AccountNumber("1000000001");
        AccountNumber b = new AccountNumber("1000000002");
        AccountNumber c = new AccountNumber("1000000003");
        AccountNumber d = new AccountNumber("1000000004");
        AccountNumber e = new AccountNumber("1000000005");
        AccountNumber missing = new AccountNumber("9999999999");

        return switch (i % 10) {
            case 0 -> new TransferRequest(i, a, b, 100); // valid
            case 1 -> new TransferRequest(i, b, c, 200); // valid
            case 2 -> new TransferRequest(i, c, d, 300); // valid
            case 3 -> new TransferRequest(i, d, e, 400); // valid (repeats pattern)
            case 4 -> new TransferRequest(i, e, a, 50);  // valid
            case 5 -> new TransferRequest(i, a, missing, 100); // unknown account
            case 6 -> new TransferRequest(i, a, b, -1); // invalid amount
            case 7 -> new TransferRequest(i, a, a, 100); // same account
            case 8 -> new TransferRequest(i, b, a, 100_000_000); // insufficient funds
            case 9 -> new TransferRequest(i, c, b, 1); // valid repeat
            default -> new TransferRequest(i, a, b, 1);
        };
    }
}