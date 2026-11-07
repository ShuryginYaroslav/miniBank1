package bank.domain;


public final class FixedCommissionPolicy implements CommissionPolicy {
    private final double fixedCommission;

    public FixedCommissionPolicy(double fixedCommission) {
        if (fixedCommission < 0) {
            throw new IllegalArgumentException("Фиксированная комиссия не может быть отрицательной");
        }
        this.fixedCommission = fixedCommission;
    }

    @Override
    public double calculate(double amount) {
        return fixedCommission;
    }
}
