package uz.pdp.soliqDost.dto.accountant;

/**
 * Business entity'siga bog'lanmasdan biznesni tanlash va ko'rsatish uchun
 * minimal ma'lumot: faqat ID va nom. Maxfiy moliyaviy ma'lumotlar yo'q.
 */
public record AccountantBusinessDto(Long id, String name) {
}
