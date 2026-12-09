package uz.pdp.soliqDost.dto.ledger;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LedgerTotalsDto(
        Long businessId,
        LocalDate from,
        LocalDate to,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal netCashFlow
) {
    public static LedgerTotalsDto empty(Long businessId, LocalDate from, LocalDate to) {
        return new LedgerTotalsDto(
                businessId,
                from,
                to,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
    }
}
