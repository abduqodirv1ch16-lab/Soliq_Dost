package uz.pdp.soliqDost.service.accountant;

import uz.pdp.soliqDost.dto.accountant.AccountantBusinessDto;

import java.util.Collection;
import java.util.List;

/**
 * M10 ning Business ma'lumotlariga bo'lgan minimal, ichki shartnomasi.
 *
 * C developerning BusinessQueryService API'si kengayganda implementatsiya
 * almashtiriladi. Accountant service boshqa modul entity yoki repository'sini
 * import qilmaydi. Egalik mutatsiyadan oldin DB yozuvi bilan tekshiriladi.
 */
public interface AccountantBusinessLookup {

    List<AccountantBusinessDto> findOwnedBusinesses(Long ownerId);

    List<AccountantBusinessDto> findBusinessesByIds(Collection<Long> businessIds);

    /**
     * Yozish tranzaksiyasi ichida biznes mavjudligini va egasini tekshiradi.
     * Muvaffaqiyatli tekshiruv keyingi grant/revoke tugaguncha blokni saqlaydi.
     */
    boolean lockOwnedBusiness(Long ownerId, Long businessId);
}
