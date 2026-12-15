package uz.pdp.soliqDost.service.ledger.api;

import uz.pdp.soliqDost.dto.ledger.LedgerTotalsDto;

import java.time.LocalDate;

public interface LedgerQueryService {
    LedgerTotalsDto getTotals(Long businessId, LocalDate from, LocalDate to);
}
