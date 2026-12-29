package uz.pdp.soliqDost.dto.accountant;

import java.util.List;

/**
 * Tadbirkor paneli uchun bitta natija: tanlash mumkin bo'lgan o'z bizneslari
 * va ularning faol buxgalter ruxsatlari.
 */
public record AccountantAccessPageDto(List<AccountantBusinessDto> businesses, List<AccountantAccessDto> accesses) {

    public AccountantAccessPageDto {
        businesses = List.copyOf(businesses);
        accesses = List.copyOf(accesses);
    }
}
