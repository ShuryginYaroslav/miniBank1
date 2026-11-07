package bank.adapters;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public class RetryNotificationDecorator implements NotificationService {
    private final NotificationService delegate;
    private final int maxAttempts;

    public RetryNotificationDecorator(NotificationService delegate, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts должен быть >= 1");
        }
        this.delegate = delegate;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void notify(String message) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                delegate.notify(message);
                return;
            } catch (RuntimeException e) {
                last = e;
            }
        }
        throw last;
    }
}
