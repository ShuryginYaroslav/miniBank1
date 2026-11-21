package minibank;

import bank.application.BankSimulation;
import bank.application.TransferService;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.ports.NotificationService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BankSimulationTest {
    @Test
    void simulationKeepsTotalBalanceInvariant() throws Exception {
        List<BankAccount> accounts = List.of(
                new DebitAccount(new AccountNumber("1000000001"), "A", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "B", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "C", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "D", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "E", 100_000)
        );
        TransferService transferService = new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        });
        BankSimulation simulation = new BankSimulation(accounts, transferService);

        simulation.run();

        double total = 0;
        for (BankAccount account : accounts) {
            total += account.getBalance();
        }
        assertEquals(500_000.0, total, 0.0001);
        assertFalse(simulation.isInconsistentStateDetected());
    }

    @Test
    void simulationRunsFiveClientThreadsAndKeepsTotals() throws Exception {
        List<BankAccount> accounts = List.of(
                new DebitAccount(new AccountNumber("1000000001"), "A", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "B", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "C", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "D", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "E", 100_000)
        );
        TransferService transferService = new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        });
        BankSimulation simulation = new BankSimulation(accounts, transferService);

        simulation.run();

        double total = 0;
        for (BankAccount account : accounts) {
            total += account.getBalance();
        }
        assertEquals(500_000.0, total, 0.0001);
        assertFalse(simulation.isInconsistentStateDetected());
        assertTrue(simulation.getSuccessfulTransfers() + simulation.getFailedTransfers() > 0);
    }

    @Test
    void initialAndFinalTotalAreRecorded() throws Exception {
        List<BankAccount> accounts = List.of(
                new DebitAccount(new AccountNumber("1000000001"), "A", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "B", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "C", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "D", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "E", 100_000)
        );
        TransferService transferService = new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        });
        BankSimulation simulation = new BankSimulation(accounts, transferService);

        simulation.run();

        assertEquals(500_000.0, simulation.getInitialTotal(), 0.0001);
        assertEquals(simulation.getInitialTotal(), simulation.getFinalTotal(), 0.0001);
    }

    @Test
    void orderedTransfersABandBACompleteWithoutDeadlock() throws Exception {
        DebitAccount a = new DebitAccount(new AccountNumber("1000000001"), "A", 100_000);
        DebitAccount b = new DebitAccount(new AccountNumber("1000000002"), "B", 100_000);
        TransferService transferService = new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        });

        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 20_000; i++) {
                try {
                    transferService.transfer(a, b, 1);
                } catch (RuntimeException ignored) {
                }
            }
        });
        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 20_000; i++) {
                try {
                    transferService.transfer(b, a, 1);
                } catch (RuntimeException ignored) {
                }
            }
        });

        t1.start();
        t2.start();
        t1.join(5000);
        t2.join(5000);

        assertFalse(t1.isAlive());
        assertFalse(t2.isAlive());
        assertEquals(200_000.0, a.getBalance() + b.getBalance(), 0.0001);
    }

    @Test
    void transferCountersAreConsistent() throws Exception {
        List<BankAccount> accounts = List.of(
                new DebitAccount(new AccountNumber("1000000001"), "A", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "B", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "C", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "D", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "E", 100_000)
        );
        TransferService transferService = new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        });
        BankSimulation simulation = new BankSimulation(accounts, transferService);

        simulation.run();

        assertTrue(simulation.getTotalAttempts() > 0);
        assertEquals(simulation.getTotalAttempts(),
                simulation.getSuccessfulTransfers() + simulation.getFailedTransfers());
    }
}