package bank.application;

import bank.application.dto.TransactionDto;
import bank.domain.TransactionStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class TransactionFileImporter {
    public List<TransactionDto> load(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Path must not be null");
        }
        List<String> lines = Files.readAllLines(path);
        List<TransactionDto> result = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i == 0 && "id;from;to;amount;status".equals(line)) {
                continue;
            }
            if (line == null || line.isBlank()) {
                throw new IllegalArgumentException("Invalid transaction line at " + (i + 1));
            }
            String[] parts = line.split(";", -1);
            if (parts.length != 5) {
                throw new IllegalArgumentException("Invalid transaction line at " + (i + 1));
            }
            try {
                long id = Long.parseLong(parts[0].trim());
                String from = parts[1].trim();
                String to = parts[2].trim();
                double amount = Double.parseDouble(parts[3].trim());
                String status = TransactionStatus.valueOf(parts[4].trim()).name();
                result.add(new TransactionDto(id, from, to, amount, status));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid transaction line at " + (i + 1), e);
            }
        }
        return result;
    }

    public long countSuccessful(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Path must not be null");
        }
        try (Stream<String> lines = Files.lines(path)) {
            return lines
                    .filter(line -> line.contains("SUCCESS"))
                    .count();
        }
    }
}