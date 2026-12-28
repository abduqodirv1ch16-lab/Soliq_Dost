package uz.pdp.soliqDost.service.auth.api;

import uz.pdp.soliqDost.dto.auth.ProfileDto;
import uz.pdp.soliqDost.dto.auth.ProfileForm;

/**
 * Foydalanuvchining profil ma'lumotlarini olish va yangilash operatsiyalari uchun service shartnomasi.
 *
 * Controller ushbu interface orqali profil bilan ishlaydi, ma'lumotlar bazasi bilan bevosita aloqaga kirmaydi.
 *
 * Metodlarga uzatiladigan userId joriy autentifikatsiya
 * ma'lumotlaridan olinishi kerak.
 */

public interface ProfileService {
    ProfileDto getProfile(Long userId);
    ProfileDto updateProfile(Long userId, ProfileForm form, String ip);
}