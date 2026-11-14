package minibank;

import bank.application.TransactionFileImporter;
import bank.application.dto.TransactionDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransactionFileImporterTest {

    @Test
    void loadSkipsHeaderAndParsesRows(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("transactions.csv");
        Files.write(path, List.of(
                "id;from;to;amount;status",
                "1;1111111111;2222222222;1000.0;SUCCESS",
                "2;3333333333;;500.0;REJECTED"
        ));

        List<TransactionDto> result = new TransactionFileImporter().load(path);

        assertEquals(2, result.size());
        assertEquals(new TransactionDto(1L, "1111111111", "2222222222", 1000.0, "SUCCESS"), result.get(0));
        assertEquals(new TransactionDto(2L, "3333333333", "", 500.0, "REJECTED"), result.get(1));
    }

    @Test
    void loadRejectsInvalidLine(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("bad.csv");
        Files.write(path, List.of("id;from;to;amount;status", "bad;1;2;x;BROKEN"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new TransactionFileImporter().load(path));
        assertTrue(ex.getMessage().contains("Invalid transaction line"));
    }

    @Test
    void countSuccessfulUsesFileContent(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("transactions.csv");
        Files.write(path, List.of(
                "id;from;to;amount;status",
                "1;1111111111;2222222222;1000.0;SUCCESS",
                "2;3333333333;;500.0;REJECTED",
                "3;4444444444;5555555555;10.0;SUCCESS"
        ));

        long count = new TransactionFileImporter().countSuccessful(path);

        assertEquals(2, count);
    }
}