package bank.domain;

import java.util.HashSet;
import java.util.Set;

public class BlockedAccountRegistry {
    private final Set<AccountNumber> blocked = new HashSet<>();

    public synchronized void block(AccountNumber number) {
        blocked.add(number);
    }

    public synchronized void unblock(AccountNumber number) {
        blocked.remove(number);
    }

    public synchronized boolean isBlocked(AccountNumber number) {
        return blocked.contains(number);
    }

    public synchronized int size() {
        return blocked.size();
    }
}