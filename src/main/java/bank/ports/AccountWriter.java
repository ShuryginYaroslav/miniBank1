package bank.ports;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;

public interface AccountWriter {
    void save(BankAccount account);

    boolean deleteById(AccountNumber number);
}