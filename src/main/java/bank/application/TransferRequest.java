package bank.application;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public record TransferRequest(
        AccountNumber from,
        AccountNumber to,
        double amount) {
}
