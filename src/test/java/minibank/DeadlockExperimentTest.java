package minibank;

import bank.application.DeadlockExperiment;
import bank.domain.AccountNumber;
import bank.domain.DebitAccount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

class DeadlockExperimentTest {
    @Test
    @Timeout(10)
    void detectsDeadlockInUnsafeABandBATransfers() throws Exception {
        DebitAccount a = new DebitAccount(new AccountNumber("1000000001"), "A", 100_000);
        DebitAccount b = new DebitAccount(new AccountNumber("1000000002"), "B", 100_000);

        boolean detected = DeadlockExperiment.runExperiment(a, b, 10_000);

        assertTrue(detected);
    }
}