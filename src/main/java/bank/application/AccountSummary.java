package bank.application;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public record AccountSummary(
        AccountNumber number,
        String type,
        double balance) {
}
