package bank.application;

import bank.ports.AccountReader;
import bank.ports.AccountRepository;
import bank.ports.AccountWriter;

import bank.domain.BankAccount;

import bank.domain.AccountNumber;

import java.util.Optional;

public class AccountService {
    private final AccountReader accountReader;
    private final AccountWriter accountWriter;

    public AccountService(AccountReader accountReader, AccountWriter accountWriter) {
        if (accountReader == null) {
            throw new IllegalArgumentException("Account reader must not be null");
        }
        if (accountWriter == null) {
            throw new IllegalArgumentException("Account writer must not be null");
        }
        this.accountReader = accountReader;
        this.accountWriter = accountWriter;
    }

    public AccountService(AccountRepository accounts) {
        this(accounts, accounts);
    }

    public void open(BankAccount account) {
        if (account == null) {
            throw new IllegalArgumentException("Account must not be null");
        }
        accountWriter.save(account);
    }

    public Optional<BankAccount> find(AccountNumber number) {
        return accountReader.findById(number);
    }

    public boolean close(AccountNumber number) {
        return accountWriter.deleteById(number);
    }
}