package uz.pdp.soliqDost.service.business;

import org.springframework.stereotype.Service;
import uz.pdp.soliqDost.service.business.api.BusinessQueryService;

@Service
public class BusinessQueryServiceImpl implements BusinessQueryService {

    @Override
    public String getRegime(Long businessId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}