package uz.pdp.soliqDost.service.ledger;

import uz.pdp.soliqDost.dto.ledger.LedgerTotalsDto;
import uz.pdp.soliqDost.service.ledger.api.LedgerQueryService;

import java.time.LocalDate;
import java.util.Objects;

public class LedgerQueryServiceStub implements LedgerQueryService {
    @Override
    public LedgerTotalsDto getTotals(Long businessId, LocalDate from, LocalDate to) {
        Objects.requireNonNull(businessId, "businessId bo'sh bo'lmasligi kerak");
        return LedgerTotalsDto.empty(businessId, from, to);
    }
}
