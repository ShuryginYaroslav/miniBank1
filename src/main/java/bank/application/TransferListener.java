package bank.application;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public interface TransferListener {
    void onTransferCompleted(Transaction transaction);
}
