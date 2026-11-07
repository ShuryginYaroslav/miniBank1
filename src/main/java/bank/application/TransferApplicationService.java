package bank.application;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public class TransferApplicationService {
    private final AccountRepository accounts;
    private final TransferService transferService;

    public TransferApplicationService(AccountRepository accounts,
                                      TransferService transferService) {
        if (accounts == null) {
            throw new IllegalArgumentException("Репозиторий счетов не может быть нулевым");
        }
        if (transferService == null) {
            throw new IllegalArgumentException("Сервис переводов не может быть нулевым");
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
