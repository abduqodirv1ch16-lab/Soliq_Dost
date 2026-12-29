package uz.pdp.soliqDost.service.accountant.api;

import uz.pdp.soliqDost.dto.accountant.AccountantAccessPageDto;
import uz.pdp.soliqDost.dto.accountant.AccountantClientDto;

import java.util.List;

/**
 * M10 buxgalter panelining service shartnomasi.
 *
 * Amal bajaruvchi ID tashqaridan uzatilmaydi, CurrentUser orqali aniqlanadi.
 * IP faqat audit uchun olinadi. Controller entity emas, DTO qabul qiladi.
 */
public interface AccountantAccessService {

    AccountantAccessPageDto getAccessPage(String ip);

    void grant(Long businessId, String accountantUsername, String ip);

    /**
     * Faqat biznes egasi bekor qila oladi. Oldin bekor qilingan bo'lsa false.
     */
    boolean revoke(Long accessId, String ip);

    List<AccountantClientDto> getClients(String ip);
}
