package uz.pdp.soliqDost.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.auth.ProfileDto;
import uz.pdp.soliqDost.dto.auth.ProfileForm;
import uz.pdp.soliqDost.dto.auth.PhoneNumberFormat;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.exception.NotFoundException;
import uz.pdp.soliqDost.repository.auth.EmailVerificationTokenRepository;
import uz.pdp.soliqDost.repository.auth.PasswordResetTokenRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.service.auth.api.ProfileService;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Foydalanuvchining profil ma'lumotlarini boshqarish bilan bog'liq
 * biznes qoidalarni amalga oshiruvchi service.
 *
 * Profil ma'lumotlarini bazadan olish, email va telefon raqamining
 * takrorlanmasligini tekshirish, kontaktlarni o'zgartirishda joriy
 * parolni tasdiqlash va tanlangan tilni saqlash uchun javobgar.
 *
 * Email o'zgarganda eski email tasdiqlash holati va ishlatilmagan
 * tasdiqlash hamda parolni tiklash tokenlari bekor qilinadi.
 *
 * Profilga kiritilgan o'zgarishlar audit jurnaliga yoziladi.
 * Yangilash amallari bitta tranzaksiya doirasida bajariladi.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private static final Set<String> SUPPORTED_LOCALES = Set.of("uz", "uz-Cyrl", "ru");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public ProfileDto getProfile(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound")));
        if (!user.isEnabled()) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.account.inactive"));
        }

        return toDto(user);
    }

    @Override
    public ProfileDto updateProfile(Long userId, ProfileForm form, String ip) {

        User user = userRepository.findByIdForUpdate(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound")));

        if (!user.isEnabled()) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.account.inactive"));
        }

        String fullName = blankToNull(form.getFullName());
        String email = blankToNull(form.getEmail());
        String phone = blankToNull(form.getPhone());
        String locale = form.getLocale();

        if (email != null) {
            email = email.toLowerCase(Locale.ROOT);
        }

        if (fullName == null || fullName.length() < 3 || fullName.length() > 150) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.profile.name"));
        }

        // Formani chetlab o'tgan service chaqiruvlarida ham telefon formati tekshiriladi.
        if (!PhoneNumberFormat.isValid(phone)) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.phone.format"));
        }

        if (email == null && phone == null) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.contact.required.alt"));
        }

        if (locale == null || !SUPPORTED_LOCALES.contains(locale)) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.locale"));
        }

        boolean emailChanged = !Objects.equals(user.getEmail(), email);
        boolean phoneChanged = !Objects.equals(user.getPhone(), phone);

        if (emailChanged || phoneChanged) {
            verifyCurrentPassword(user, form.getCurrentPassword());
        }

        if (emailChanged && email != null && userRepository.existsByEmail(email)) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.email.in.use"));
        }

        if (phoneChanged && phone != null && userRepository.existsByPhone(phone)) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.phone.in.use"));
        }

        boolean profileChanged = !Objects.equals(user.getFullName(), fullName) || emailChanged || phoneChanged || !Objects.equals(user.getLocale(), locale);

        if (!profileChanged) {
            return toDto(user);
        }

        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setLocale(locale);

        if (emailChanged) {
            user.setEmailVerifiedAt(null);
        }

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.profile.save"));
        }

        if (emailChanged) {
            invalidateEmailTokens(userId);
        }

        auditLogService.log(userId, "PROFILE_UPDATED", "User", userId.toString(), ip);

        return toDto(user);
    }

    /**
     * Email yoki telefon raqami o'zgartirilayotganida foydalanuvchining joriy parolini tekshiradi.
     */

    private void verifyCurrentPassword(User user, String password) {

        if (password == null || password.isBlank()) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.contact.password"));
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72 || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.password.invalid"));
        }
    }

    /**
     * Email o'zgargandan keyin avvalgi emailga bog'langan, hali ishlatilmagan tokenlarni bekor qiladi.
     *
     * O'zgarishlar JPA Dirty Checking orqali tranzaksiya yakunida ma'lumotlar bazasiga saqlanadi.
     */

    private void invalidateEmailTokens(Long userId) {
        OffsetDateTime now = OffsetDateTime.now();
        emailVerificationTokenRepository.findAllByUserIdAndUsedAtIsNull(userId).forEach(token -> token.setUsedAt(now));

        passwordResetTokenRepository.findAllByUserIdAndUsedAtIsNull(userId).forEach(token -> token.setUsedAt(now));
    }

    /**
     * User entity'ni profil sahifasiga uzatiladigan DTO'ga aylantiradi.
     */

    private ProfileDto toDto(User user) {
        return new ProfileDto(user.getUsername(), user.getFullName(), user.getEmail(), user.getPhone(), user.getLocale(), user.getEmail() != null && user.getEmailVerifiedAt() != null, user.isMfaEnabled());
    }

    /**
     * Bo'sh qiymatlarni null holatiga o'tkazadi,
     * mavjud qiymatlarning chetidagi bo'sh joylarni olib tashlaydi.
     */

    private String blankToNull(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}