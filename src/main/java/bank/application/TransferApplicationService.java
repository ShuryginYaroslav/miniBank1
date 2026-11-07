package bank.application;

import bank.ports.AccountReader;
import bank.domain.Transaction;
import bank.domain.CommissionPolicy;
import bank.domain.BankAccount;
import bank.domain.AccountNumber;

public class TransferApplicationService {
    private final AccountReader accounts;
    private final TransferService transferService;

    public TransferApplicationService(AccountReader accounts,
                                      TransferService transferService) {
        if (accounts == null) {
            throw new IllegalArgumentException("Account repository must not be null");
        }
        if (transferService == null) {
            throw new IllegalArgumentException("Transfer service must not be null");
        }
        this.accounts = accounts;
        this.transferService = transferService;
    }

    public void transfer(AccountNumber fromNumber, AccountNumber toNumber, double amount) {
        BankAccount from = accounts.findById(fromNumber)
                .orElseThrow(() -> new IllegalArgumentException("Счёт отправителя не найден"));
        BankAccount to = accounts.findById(toNumber)
                .orElseThrow(() -> new IllegalArgumentException("Счёт получателя не найден"));
        transferService.transfer(from, to, amount);
    }
}