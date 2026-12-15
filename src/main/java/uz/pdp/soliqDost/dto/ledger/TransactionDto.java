package uz.pdp.soliqDost.dto.ledger;


import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionDto(
        Long id,
        Long businessId,
        TransactionType type,
        BigDecimal amount,
        Long categoryId,
        String categoryName,
        LocalDate date,
        String note
) {
}