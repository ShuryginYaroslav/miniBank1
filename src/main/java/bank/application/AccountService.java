package bank.application;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

import java.util.Optional;

public class AccountService {
    private final AccountRepository accounts;

    public AccountService(AccountRepository accounts) {
        if (accounts == null) {
            throw new IllegalArgumentException("Репозиторий счетов не может быть нулевым");
        }
        this.accounts = accounts;
    }

    public void open(BankAccount account) {
        if (account == null) {
            throw new IllegalArgumentException("Счёт не может быть null");
        }
        accounts.save(account);
    }

    public Optional<BankAccount> find(AccountNumber number) {
        return accounts.findById(number);
    }

    public boolean close(AccountNumber number) {
        return accounts.deleteById(number);
    }
}
