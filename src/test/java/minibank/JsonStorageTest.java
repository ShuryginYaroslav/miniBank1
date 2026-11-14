package minibank;

import bank.application.JsonStorage;
import bank.application.dto.AccountDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonStorageTest {

    @Test
    void saveAccountsCreatesJsonFile(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("data/accounts.json");
        JsonStorage storage = new JsonStorage();
        List<AccountDto> accounts = List.of(
                new AccountDto("1111111111", "Ivan", 1000.0, "DebitAccount"),
                new AccountDto("2222222222", "Anna", 500.0, "SavingsAccount")
        );

        storage.saveAccounts(path, accounts);

        assertTrue(Files.exists(path));
        String json = Files.readString(path);
        assertTrue(json.contains("\"number\" : \"1111111111\""));
        assertTrue(json.contains("\"owner\" : \"Ivan\""));
        assertTrue(json.contains("\"type\" : \"SavingsAccount\""));
    }

    @Test
    void loadAccountsReadsSavedJson(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("data/accounts.json");
        JsonStorage storage = new JsonStorage();
        List<AccountDto> accounts = List.of(
                new AccountDto("1111111111", "Ivan", 1000.0, "DebitAccount"),
                new AccountDto("2222222222", "Anna", 500.0, "SavingsAccount")
        );
        storage.saveAccounts(path, accounts);

        List<AccountDto> loaded = storage.loadAccounts(path);

        assertEquals(accounts, loaded);
    }
}