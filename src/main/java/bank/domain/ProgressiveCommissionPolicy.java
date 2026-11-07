package bank.domain;


public final class ProgressiveCommissionPolicy implements CommissionPolicy {
    private final double baseRate;
    private final double upperRate;
    private final double threshold;

    public ProgressiveCommissionPolicy(double baseRate, double upperRate, double threshold) {
        if (baseRate < 0 || upperRate < 0) {
            throw new IllegalArgumentException("Ставки не могут быть отрицательными");
        }
        this.baseRate = baseRate;
        this.upperRate = upperRate;
        this.threshold = threshold;
    }

    @Override
    public double calculate(double amount) {
        if (amount <= threshold) {
            return amount * baseRate;
        }
        return threshold * baseRate + (amount - threshold) * upperRate;
    }
}
