package minibank;

import java.util.Optional;

public interface AccountRepository {
    Optional<BankAccount> findById(AccountNumber number);

    void save(BankAccount account);

    boolean existsById(AccountNumber number);

    boolean deleteById(AccountNumber number);

    java.util.List<BankAccount> findAll();

    int size();
}
