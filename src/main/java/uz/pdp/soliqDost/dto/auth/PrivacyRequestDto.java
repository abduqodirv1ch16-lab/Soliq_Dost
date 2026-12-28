package uz.pdp.soliqDost.dto.auth;

import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequestStatus;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequestType;

import java.time.Instant;

/**
 * Faqat joriy foydalanuvchining so'rov tarixini ko'rsatish uchun DTO.
 * JPA entity va ichki foydalanuvchi identifikatori view'ga uzatilmaydi.
 */
public record PrivacyRequestDto(Long id, PrivacyRequestType type, PrivacyRequestStatus status, Instant createdAt) { }
