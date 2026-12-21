package uz.pdp.soliqDost.service.calendar;

import org.springframework.stereotype.Service;
import uz.pdp.soliqDost.service.calendar.api.RegimeLookup;

import java.util.Optional;

/** Vaqtincha: rejim noma'lum, filtr qo'llanmaydi. C ning haqiqiy implementatsiyasi qo'shilganda o'chiriladi. */
@Service
public class RegimeLookupStub implements RegimeLookup {

    @Override
    public Optional<String> regimeOf(Long businessId) {
        return Optional.empty();
    }
}
