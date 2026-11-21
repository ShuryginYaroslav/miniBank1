package bank.application;

import bank.domain.TransactionStatus;

import bank.domain.TransferLimitExceededException;

import bank.domain.InvalidAmountException;

import bank.domain.TransactionJournal;

import bank.domain.BlockedAccountRegistry;

import bank.domain.AccountNumber;

import bank.ports.NotificationService;

import bank.domain.TransactionType;

import bank.domain.Transaction;

import bank.domain.CommissionPolicy;

import bank.domain.BankAccount;

import bank.domain.Audited;

@Audited
public class TransferService {
    private static final double TRANSFER_LIMIT = 50_000;

    private final CommissionPolicy commissionPolicy;
    private final NotificationService notificationService;
    private final BlockedAccountRegistry blockedAccounts;
    private final TransactionJournal journal;

    public TransferService(CommissionPolicy commissionPolicy, NotificationService notificationService) {
        this(commissionPolicy, notificationService, new BlockedAccountRegistry(), new TransactionJournal());
    }

    public TransferService(CommissionPolicy commissionPolicy, NotificationService notificationService,
                           BlockedAccountRegistry blockedAccounts) {
        this(commissionPolicy, notificationService, blockedAccounts, new TransactionJournal());
    }

    public TransferService(CommissionPolicy commissionPolicy, NotificationService notificationService,
                           BlockedAccountRegistry blockedAccounts, TransactionJournal journal) {
        if (commissionPolicy == null) {
            throw new IllegalArgumentException("Комиссия не может быть пустой");
        }
        if (notificationService == null) {
            throw new IllegalArgumentException("Сервис уведомлений не может быть пустым");
        }
        if (blockedAccounts == null) {
            throw new IllegalArgumentException("Реестр заблокированных не может быть пустым");
        }
        if (journal == null) {
            throw new IllegalArgumentException("Журнал транзакций не может быть пустым");
        }
        this.commissionPolicy = commissionPolicy;
        this.notificationService = notificationService;
        this.blockedAccounts = blockedAccounts;
        this.journal = journal;
    }

    public boolean isBlocked(AccountNumber number) {
        return blockedAccounts.isBlocked(number);
    }

    public void transfer(BankAccount from, BankAccount to, double amount) {
        if (amount <= 0) {
            throw new InvalidAmountException("Сумма перевода должна быть положительной");
        }
        if (from == null || to == null) {
            throw new IllegalArgumentException("Счёт не может быть null");
        }
        if (blockedAccounts.isBlocked(from.getNumber())) {
            throw new IllegalStateException("Source account is blocked");
        }
        if (from.equals(to)) {
            throw new IllegalArgumentException("Нельзя перевести на тот же счёт");
        }
        if (amount > TRANSFER_LIMIT) {
            throw new TransferLimitExceededException("Превышен лимит перевода");
        }

        double commission = commissionPolicy.calculate(amount);
        double totalToWithdraw = amount + commission;

        BankAccount first = from.getId().value().compareTo(to.getId().value()) < 0 ? from : to;
        BankAccount second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                from.withdraw(totalToWithdraw);
                to.deposit(amount);
                notificationService.notify("Трансфер " + amount + " завершен");
                journal.add(new Transaction(
                        (long) (journal.size() + 1),
                        TransactionType.TRANSFER,
                        from.getNumber(),
                        amount,
                        TransactionStatus.SUCCESS
                ));
            }
        }
    }
}