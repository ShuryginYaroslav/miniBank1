package minibank;

import bank.application.TransactionFileExporter;
import bank.domain.AccountNumber;
import bank.domain.Transaction;
import bank.domain.TransactionStatus;
import bank.domain.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransactionFileExporterTest {

    @Test
    void exportCreatesFileAndWritesHeaderAndRows(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("export/transactions.csv");
        TransactionFileExporter exporter = new TransactionFileExporter();
        List<Transaction> transactions = List.of(
                new Transaction(1L, TransactionType.TRANSFER, new AccountNumber("1111111111"), 1000.0, TransactionStatus.SUCCESS),
                new Transaction(2L, TransactionType.DEPOSIT, new AccountNumber("3333333333"), 500.0, TransactionStatus.REJECTED)
        );

        exporter.export(path, transactions);

        assertTrue(Files.exists(path));
        List<String> lines = Files.readAllLines(path);
        assertEquals(List.of(
                "id;from;to;amount;status",
                "1;1111111111;;1000.0;SUCCESS",
                "2;3333333333;;500.0;REJECTED"
        ), lines);
    }
}