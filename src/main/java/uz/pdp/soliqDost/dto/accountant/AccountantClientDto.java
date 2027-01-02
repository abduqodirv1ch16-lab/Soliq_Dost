package uz.pdp.soliqDost.dto.accountant;

import java.time.Instant;

/**
 * Buxgalterga ayni paytda ruxsat berilgan mijoz biznesi.
 * View'ga User entity'si, parol xeshi va TOTP secret chiqarilmaydi.
 */
public record AccountantClientDto(Long businessId, String businessName, Instant grantedAt) {
}
