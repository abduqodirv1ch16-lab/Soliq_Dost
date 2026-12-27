package uz.pdp.soliqDost.service.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.pdp.soliqDost.common.Role;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.exception.NotFoundException;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;
import uz.pdp.soliqDost.service.auth.api.TwoFactorSettingsService;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.OptionalLong;

/**
 * Ikki bosqichli autentifikatsiya sozlamalari bilan bog'liq biznes qoidalarni amalga oshiruvchi service.
 *
 * 2FA funksiyasini yoqishda foydalanuvchining paroli va Authenticator kodi tekshiriladi, maxfiy kalit
 * shifrlanadi va ma'lumotlar bazasiga saqlanadi.
 *
 * Login jarayonida secret shifrdan chiqarilib, TOTP kodi tekshiriladi. Oxirgi ishlatilgan vaqt oralig'i
 * orqali koddan qayta foydalanishning oldi olinadi.
 *
 * ADMIN va ACCOUNTANT rollari uchun 2FA majburiy.
 * Ushbu rollardagi foydalanuvchilarga 2FA funksiyasini
 * mustaqil ravishda o'chirishga ruxsat berilmaydi.
 */


@Service
@Transactional
public class TwoFactorSettingsServiceImpl implements TwoFactorSettingsService {

    private final UserRepository userRepository;
    private final TwoFactorService twoFactorService;
    private final PasswordEncoder passwordEncoder;
    private final MfaSecretCipher mfaSecretCipher;
    public TwoFactorSettingsServiceImpl(
            UserRepository userRepository,
            TwoFactorService twoFactorService,
            PasswordEncoder passwordEncoder,
            MfaSecretCipher mfaSecretCipher
    ) {
        this.userRepository = userRepository;
        this.twoFactorService = twoFactorService;
        this.passwordEncoder = passwordEncoder;
        this.mfaSecretCipher = mfaSecretCipher;
    }

    @Override
    public void enable(Long userId, String secret, String code, String currentPassword) {

        User user = findLockedUser(userId);
        checkPassword(user, currentPassword);

        if (user.isMfaEnabled()) {throw new BusinessRuleException(AuthMessages.text("auth.error.mfa.enabled"));}

        OptionalLong step = twoFactorService.findMatchingTimeStep(secret, code);

        if (step.isEmpty()) {
            throw invalidCode();
        }

        user.setMfaSecret(mfaSecretCipher.encrypt(userId, secret));

        user.setMfaEnabled(true);
        user.setMfaLastUsedStep(step.getAsLong());
        userRepository.save(user);
    }

    @Override
    public void disable(Long userId, String currentPassword, String code) {

        User user = findLockedUser(userId);

        if (requiresMfa(user)) {throw new BusinessRuleException(
                AuthMessages.text("auth.error.mfa.required")
        );
        }

        if (!user.isMfaEnabled()) {
            return;
        }

        checkPassword(user, currentPassword);

        String secret = mfaSecretCipher.decrypt(userId, user.getMfaSecret());

        OptionalLong step = findUnusedStep(user, secret, code);

        if (step.isEmpty()) {
            throw invalidCode();
        }

        user.setMfaEnabled(false);
        user.setMfaSecret(null);
        user.setMfaLastUsedStep(null);

        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEnabled(Long userId) {

        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound"))).isMfaEnabled();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isRequired(Long userId) {

        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound")));
        return requiresMfa(user);
    }

    @Override
    public boolean verifyLoginCode(Long userId, String code, String expectedPasswordHash) {

        User user = userRepository.findByIdForUpdate(userId).orElse(null);

        if (user == null || !user.isEnabled() || !user.isMfaEnabled() || user.getMfaSecret() == null || expectedPasswordHash == null || !Objects.equals(user.getPasswordHash(), expectedPasswordHash)) {

            return false;
        }

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(OffsetDateTime.now())) {
            return false;
        }

        String secret = mfaSecretCipher.decrypt(userId, user.getMfaSecret());

        OptionalLong step = findUnusedStep(user, secret, code);

        if (step.isEmpty()) {
            return false;
        }

        user.setMfaLastUsedStep(step.getAsLong());
        userRepository.save(user);
        return true;
    }

    /**
     * TOTP kodining vaqt oralig'ini aniqlaydi va u oldin ishlatilgan bo'lsa, kodni rad etadi.
     *
     * Ushbu metod user yozuvi bloklangan tranzaksiya ichida chaqirilishi kerak.
     */

    private OptionalLong findUnusedStep(User user, String secret, String code) {

        OptionalLong step = twoFactorService.findMatchingTimeStep(secret, code);

        if (step.isEmpty()) {
            return OptionalLong.empty();
        }

        Long lastStep = user.getMfaLastUsedStep();

        if (lastStep != null && step.getAsLong() <= lastStep) {
            return OptionalLong.empty();
        }

        return step;
    }

    private boolean requiresMfa(User user) {
        return user.getRole() == Role.ADMIN || user.getRole() == Role.ACCOUNTANT;
    }

    private User findLockedUser(Long userId) {

        User user = userRepository.findByIdForUpdate(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound")));

        if (!user.isEnabled()) {throw new BusinessRuleException(AuthMessages.text("auth.error.account.inactive"));}

        return user;
    }

    private void checkPassword(User user, String currentPassword) {

        if (currentPassword == null || currentPassword.isBlank() || currentPassword.getBytes(StandardCharsets.UTF_8).length > 72 || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {

            throw new BusinessRuleException(AuthMessages.text("auth.error.password.invalid.alt"));
        }
    }

    private BusinessRuleException invalidCode() {

        return new BusinessRuleException(AuthMessages.text("auth.error.mfa.code"));
    }
}