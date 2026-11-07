package bank.adapters;

import bank.ports.NotificationService;


public class CountingNotificationDecorator implements NotificationService {
    private final NotificationService delegate;
    private int count;

    public CountingNotificationDecorator(NotificationService delegate) {
        this.delegate = delegate;
    }

    @Override
    public void notify(String message) {
        count++;
        delegate.notify(message);
    }

    public int getCount() {
        return count;
    }
}
