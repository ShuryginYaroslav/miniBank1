package bank.adapters;

import bank.ports.AccountRepository;

import bank.domain.BankAccount;

import bank.domain.AccountNumber;


import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryAccountRepository implements AccountRepository {
    private final Map<AccountNumber, BankAccount> values = new ConcurrentHashMap<>();

    @Override
    public void save(BankAccount account) {
        if (account == null) {
            throw new IllegalArgumentException("Value must not be null");
        }
        values.put(account.getId(), account);
    }

    @Override
    public Optional<BankAccount> findById(AccountNumber number) {
        return Optional.ofNullable(values.get(number));
    }

    @Override
    public boolean existsById(AccountNumber number) {
        return values.containsKey(number);
    }

    @Override
    public boolean deleteById(AccountNumber number) {
        return values.remove(number) != null;
    }

    @Override
    public List<BankAccount> findAll() {
        return new ArrayList<>(values.values());
    }

    @Override
    public int size() {
        return values.size();
    }
}
