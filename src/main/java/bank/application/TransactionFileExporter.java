package bank.application;

import bank.domain.Transaction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class TransactionFileExporter {
    public void export(Path path, List<Transaction> transactions) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Path must not be null");
        }
        if (transactions == null) {
            throw new IllegalArgumentException("Transactions must not be null");
        }
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        List<String> lines = new java.util.ArrayList<>();
        lines.add("id;from;to;amount;status");
        lines.addAll(transactions.stream()
                .map(tx -> tx.id()
                        + ";" + tx.account().value()
                        + ";" + ""
                        + ";" + tx.amount()
                        + ";" + tx.status().name())
                .toList());
        Files.write(path, lines);
    }
}