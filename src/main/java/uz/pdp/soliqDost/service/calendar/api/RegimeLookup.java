package uz.pdp.soliqDost.service.calendar.api;

import java.util.Optional;

/** C ning BusinessQueryService.getRegime(businessId) tayyor bo'lganda shunga ulanadi. */
public interface RegimeLookup {

    Optional<String> regimeOf(Long businessId);
}
