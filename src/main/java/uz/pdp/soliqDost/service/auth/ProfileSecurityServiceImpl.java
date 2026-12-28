package uz.pdp.soliqDost.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.auth.ChangePasswordForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.exception.NotFoundException;
import uz.pdp.soliqDost.repository.auth.PasswordResetTokenRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.exception.IncorrectCurrentPasswordException;
import uz.pdp.soliqDost.service.auth.api.ProfileSecurityService;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * Foydalanuvchi profilining xavfsizlik sozlamalari bilan bog'liq
 * parol almashtirish biznes qoidalarini amalga oshiruvchi service.
 *
 * Parolni almashtirishdan oldin foydalanuvchining hisobi faol
 * ekanligi, joriy paroli to'g'riligi va yangi parolning
 * loyiha parol siyosatiga mosligi tekshiriladi.
 *
 * Yangi parol PasswordEncoder yordamida xeshlanadi.
 * Ochiq ko'rinishdagi parollar ma'lumotlar bazasiga
 * yoki audit jurnaliga yozilmaydi.
 *
 * Parol o'zgargandan keyin ishlatilmagan parolni tiklash
 * tokenlari bekor qilinadi va eski tiklash havolalari
 * orqali hisob parolini o'zgartirishning oldi olinadi.
 *
 * Barcha o'zgarishlar bitta tranzaksiya ichida bajariladi.
 * User yozuvi bloklanishi parallel so'rovlar orasidagi
 * ma'lumotlar nomuvofiqligining oldini olishga yordam beradi.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ProfileSecurityServiceImpl implements ProfileSecurityService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final AuditLogService auditLogService;

    @Override
    public void changePassword(Long userId, ChangePasswordForm form, String ip) {

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound")));

        if (!user.isEnabled()) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.account.inactive"));
        }

        if (!Objects.equals(form.getNewPassword(), form.getConfirmPassword())) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.password.mismatch.alt"));
        }

        passwordPolicy.validate(form.getNewPassword());

        verifyCurrentPassword(user, form.getCurrentPassword());

        if (Objects.equals(form.getCurrentPassword(), form.getNewPassword())) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.password.same"));
        }

        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);

        userRepository.save(user);

        invalidatePasswordResetTokens(userId);

        auditLogService.log(userId, "PASSWORD_CHANGED", "User", userId.toString(), ip);
    }

    /**
     * Foydalanuvchi kiritgan joriy parolni bazada saqlangan
     * BCrypt xeshi bilan solishtiradi.
     *
     * BCrypt uchun ruxsat etilgan uzunlikdan oshgan qiymatlar
     * passwordEncoder metodiga uzatilmaydi.
     */
    private void verifyCurrentPassword(User user, String currentPassword) {

        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IncorrectCurrentPasswordException();
        }

        if (currentPassword.getBytes(StandardCharsets.UTF_8).length > 72 ||
                !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new IncorrectCurrentPasswordException();
        }
    }

    /**
     * Foydalanuvchiga avval berilgan va hali ishlatilmagan
     * parolni tiklash tokenlarini bekor qiladi.
     *
     * Tokenlarning usedAt qiymati yangilanadi va JPA Dirty
     * Checking orqali tranzaksiya yakunida bazaga saqlanadi.
     */
    private void invalidatePasswordResetTokens(Long userId) {

        OffsetDateTime now = OffsetDateTime.now();

        passwordResetTokenRepository.findAllByUserIdAndUsedAtIsNull(userId)
                .forEach(token -> token.setUsedAt(now));
    }
}
