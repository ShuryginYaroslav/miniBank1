package minibank;

import bank.application.JsonStorage;
import bank.application.dto.AccountDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonStorageTest {

    @Test
    void roundTripPreservesAccountData(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("data/accounts.json");
        JsonStorage storage = new JsonStorage();
        List<AccountDto> source = List.of(
                new AccountDto("1111111111", "Ivan", 1000.0, "DebitAccount"),
                new AccountDto("2222222222", "Anna", 500.0, "SavingsAccount"),
                new AccountDto("3333333333", "Oleg", -200.0, "CreditAccount")
        );

        storage.saveAccounts(path, source);
        List<AccountDto> restored = storage.loadAccounts(path);

        assertEquals(source, restored);
    }

    @Test
    void roundTripPreservesEmptyList(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("empty/accounts.json");
        JsonStorage storage = new JsonStorage();
        List<AccountDto> source = List.of();

        storage.saveAccounts(path, source);
        List<AccountDto> restored = storage.loadAccounts(path);

        assertEquals(source, restored);
    }

    @Test
    void loadAccountsRejectsInvalidJson(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("broken/accounts.json");
        Files.createDirectories(path.getParent());
        Files.writeString(path, "{not-json");

        assertThrows(IOException.class, () -> new JsonStorage().loadAccounts(path));
    }

    @Test
    void loadAccountsRejectsMissingFile(@TempDir Path tempDir) {
        Path path = tempDir.resolve("missing/accounts.json");

        assertThrows(IOException.class, () -> new JsonStorage().loadAccounts(path));
    }
}