package minibank;

public interface TransferListener {
    void onTransferCompleted(Transaction transaction);
}
