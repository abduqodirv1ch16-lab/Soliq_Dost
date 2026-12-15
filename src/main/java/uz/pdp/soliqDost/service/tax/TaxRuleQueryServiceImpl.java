package uz.pdp.soliqDost.service.tax;

import org.springframework.stereotype.Service;
import uz.pdp.soliqDost.service.tax.api.TaxRuleQueryService;

import java.math.BigDecimal;

@Service
public class TaxRuleQueryServiceImpl implements TaxRuleQueryService {
    @Override
    public BigDecimal currentVatRate() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
