package bank.ports;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;

import java.util.List;
import java.util.Optional;

public interface AccountReader {
    Optional<BankAccount> findById(AccountNumber number);

    boolean existsById(AccountNumber number);

    List<BankAccount> findAll();

    int size();
}