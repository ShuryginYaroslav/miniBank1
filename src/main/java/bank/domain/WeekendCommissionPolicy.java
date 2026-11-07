package bank.domain;


import java.time.Clock;
import java.time.LocalDate;

public final class WeekendCommissionPolicy implements CommissionPolicy {
    private final Clock clock;
    private final double rate;

    public WeekendCommissionPolicy(Clock clock, double rate) {
        if (rate < 0) {
            throw new IllegalArgumentException("Ставка выходного дня не может быть отрицательной");
        }
        this.clock = clock;
        this.rate = rate;
    }

    @Override
    public double calculate(double amount) {
        LocalDate today = LocalDate.now(clock);
        if (today.getDayOfWeek().getValue() >= 6) {
            return amount * rate;
        }
        return 0;
    }
}
