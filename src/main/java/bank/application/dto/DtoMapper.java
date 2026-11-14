package bank.application.dto;

import bank.domain.Transaction;

public final class DtoMapper {
    private DtoMapper() {
    }

    public static AccountDto fromDomain(bank.domain.BankAccount account) {
        return AccountDto.fromDomain(account);
    }

    public static TransactionDto fromDomain(Transaction transaction) {
        return new TransactionDto(
                transaction.id(),
                transaction.account().value(),
                null,
                transaction.amount(),
                transaction.status().name()
        );
    }
}