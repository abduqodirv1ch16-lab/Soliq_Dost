package uz.pdp.soliqDost.service.tax.api;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface TaxCalculationService {

    public BigDecimal calculate(Long businessId, LocalDate from, LocalDate to);

}
