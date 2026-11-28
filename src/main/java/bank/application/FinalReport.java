package bank.application;

import java.util.List;

public record FinalReport(
        boolean complete,
        RequestStatistics statistics,
        BankStateSnapshot bankState,
        List<String> errors
) {
    public FinalReport {
        errors = errors == null ? List.of() : List.copyOf(errors);
    }
}