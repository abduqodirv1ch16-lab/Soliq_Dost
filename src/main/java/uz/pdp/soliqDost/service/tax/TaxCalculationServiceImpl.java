package uz.pdp.soliqDost.service.tax;

import org.springframework.stereotype.Service;
import uz.pdp.soliqDost.service.tax.api.TaxCalculationService;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class TaxCalculationServiceImpl implements TaxCalculationService {

    @Override
    public BigDecimal calculate(Long businessId, LocalDate from, LocalDate to) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
