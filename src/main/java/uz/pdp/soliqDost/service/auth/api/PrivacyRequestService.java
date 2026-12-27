package uz.pdp.soliqDost.service.auth.api;

import uz.pdp.soliqDost.dto.auth.PrivacyRequestDto;
import uz.pdp.soliqDost.dto.auth.ProfileExportDto;

import java.util.List;

/**
 * Profilning maxfiylik bo'limi uchun shartnoma.
 * Egasi so'rov yozuvlarini ko'rishi, hisobni o'chirish yoki to'liq eksport
 * qilishni so'rashi va o'zining asosiy profil ma'lumotlarini yuklab olishi mumkin.
 */
public interface PrivacyRequestService {

    List<PrivacyRequestDto> getRequests(Long userId);

    boolean requestDeletion(Long userId, String currentPassword, String ip);

    boolean requestExport(Long userId, String currentPassword, String ip);

    ProfileExportDto exportProfile(Long userId, String currentPassword, String ip);
}
