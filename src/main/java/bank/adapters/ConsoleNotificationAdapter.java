package bank.adapters;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public class ConsoleNotificationAdapter implements NotificationService {
    @Override
    public void notify(String message) {
        System.out.println(message);
    }
}
