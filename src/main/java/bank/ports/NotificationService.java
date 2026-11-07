package bank.ports;

import bank.domain.*;

@FunctionalInterface
public interface NotificationService {
    void notify(String message);
}
