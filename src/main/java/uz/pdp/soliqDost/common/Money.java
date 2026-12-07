package uz.pdp.soliqDost.common;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
public record Money(BigDecimal amount) {
    public Money {
        Objects.requireNonNull(amount, "Summa bo'sh bo'lishi mumkin emas");
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }
    public static Money of(BigDecimal amount) { return new Money(amount); }
    public static Money zero() { return new Money(BigDecimal.ZERO); }
    public Money add(Money other) { return new Money(this.amount.add(other.amount)); }
    public Money subtract(Money other) { return new Money(this.amount.subtract(other.amount)); }
}
