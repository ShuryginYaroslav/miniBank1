package bank.application;

import bank.domain.AccountNumber;

public record TransferRequest(
        long id,
        AccountNumber from,
        AccountNumber to,
        double amount) {
}