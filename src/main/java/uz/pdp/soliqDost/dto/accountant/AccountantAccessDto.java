package uz.pdp.soliqDost.dto.accountant;

import java.time.Instant;

/**
 * Tadbirkorning faol ruxsatlar ro'yxatidagi bitta yozuv.
 * Faqat egasiga tegishli ruxsat va buxgalterning username'i ko'rsatiladi.
 */
public record AccountantAccessDto(Long id, Long businessId, String businessName,
                                  String accountantUsername, Instant grantedAt) {
}
