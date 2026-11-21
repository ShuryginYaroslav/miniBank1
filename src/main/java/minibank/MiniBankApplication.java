package minibank;

import bank.application.BankSimulation;
import bank.application.TransferService;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.domain.NoCommission;
import bank.ports.NotificationService;

import java.util.List;

public class MiniBankApplication {
    public static void main(String[] args) throws InterruptedException {
        List<BankAccount> accounts = List.of(
                new DebitAccount(new AccountNumber("1000000001"), "Ivan", 100_000),
                new DebitAccount(new AccountNumber("1000000002"), "Anna", 100_000),
                new DebitAccount(new AccountNumber("1000000003"), "Petr", 100_000),
                new DebitAccount(new AccountNumber("1000000004"), "Maria", 100_000),
                new DebitAccount(new AccountNumber("1000000005"), "Alex", 100_000)
        );

        TransferService transferService = new TransferService(new NoCommission(), new NotificationService() {
            @Override
            public void notify(String message) {
            }
        });

        BankSimulation simulation = new BankSimulation(accounts, transferService);
        simulation.run();
    }
}