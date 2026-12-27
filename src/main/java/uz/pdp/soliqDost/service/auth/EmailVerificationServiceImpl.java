package uz.pdp.soliqDost.service.auth;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.pdp.soliqDost.domain.entity.auth.EmailVerificationToken;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.auth.EmailVerificationStatusDto;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.exception.NotFoundException;
import uz.pdp.soliqDost.repository.auth.EmailVerificationTokenRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.service.auth.api.EmailVerificationService;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * Foydalanuvchining email manzilini tasdiqlash bilan bog'liq biznes mantiqni amalga oshiruvchi service.

 * Email holatini aniqlaydi, xavfsiz tasdiqlash tokenini
 * yaratadi, tokenning xeshini bazaga saqlaydi va email yuborish uchun Spring Event chiqaradi.

 * Tasdiqlash vaqtida tokenning amal qilish muddati,
 * ishlatilganlik holati, foydalanuvchiga tegishliligi va email manzili o'zgarmaganligini tekshiradi.

 * Muvaffaqiyatli tasdiqlashdan keyin User entity yangilanadi, eski tokenlar bekor qilinadi va bajarilgan amal audit jurnaliga yoziladi.
 */


@Service
@Transactional
public class EmailVerificationServiceImpl implements EmailVerificationService {

    private static final int EXPIRATION_MINUTES = 30;

    private static final int REQUEST_INTERVAL_SECONDS = 60;

    private final UserRepository userRepository;

    private final EmailVerificationTokenRepository tokenRepository;

    private final PasswordResetTokenGenerator tokenGenerator;

    private final ApplicationEventPublisher eventPublisher;

    private final AuditLogService auditLogService;

    public EmailVerificationServiceImpl(
            UserRepository userRepository,
            EmailVerificationTokenRepository tokenRepository,
            PasswordResetTokenGenerator tokenGenerator,
            ApplicationEventPublisher eventPublisher,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.tokenGenerator = tokenGenerator;
        this.eventPublisher = eventPublisher;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public EmailVerificationStatusDto getStatus(Long userId) {

        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound")));

        if (!user.isEnabled()) {throw new BusinessRuleException(AuthMessages.text("auth.error.account.inactive"));}

        return new EmailVerificationStatusDto(user.getEmail(), user.getEmailVerifiedAt() != null);
    }

    @Override
    public void requestVerification(Long userId) {

        User user = userRepository.findByIdForUpdate(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound")));

        if (!user.isEnabled()) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.account.inactive"));
        }

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.email.missing"));
        }

        if (user.getEmailVerifiedAt() != null) {
            return;
        }

        boolean recentlyRequested = tokenRepository.findFirstByUserIdOrderByIdDesc(userId)
                .map(token -> token.getCreatedAt()
                        .isAfter(Instant.now().minusSeconds(REQUEST_INTERVAL_SECONDS))).orElse(false);

        if (recentlyRequested) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.email.wait"));
        }

        invalidateTokens(userId);
        String rawToken = tokenGenerator.generateToken();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUserId(userId);
        token.setEmail(user.getEmail());
        token.setTokenHash(tokenGenerator.hashToken(rawToken));

        token.setExpiresAt(OffsetDateTime.now().plusMinutes(EXPIRATION_MINUTES));
        tokenRepository.save(token);

        eventPublisher.publishEvent(new EmailVerificationRequestedEvent(user.getEmail(), rawToken));
    }

    @Override
    public void verifyEmail(Long userId, String rawToken, String ip) {

        if (rawToken == null || !rawToken.matches("[A-Za-z0-9_-]{43}")) {
            throw invalidToken();
        }

        User user = userRepository.findByIdForUpdate(userId).orElseThrow(this::invalidToken);

        if (!user.isEnabled() || user.getEmail() == null || user.getEmailVerifiedAt() != null) {
            throw invalidToken();
        }

        String tokenHash = tokenGenerator.hashToken(rawToken);

        EmailVerificationToken token = tokenRepository.findByTokenHashAndUserId(tokenHash, userId).orElseThrow(this::invalidToken);

        OffsetDateTime now = OffsetDateTime.now();

        if (!token.isValidAt(now)) {
            throw invalidToken();
        }

        if (!Objects.equals(user.getEmail(), token.getEmail())) {
            throw invalidToken();
        }

        user.setEmailVerifiedAt(now);

        userRepository.save(user);

        invalidateTokens(userId);

        auditLogService.log(userId, "EMAIL_VERIFIED", "User", userId.toString(), ip);
    }

    /**
     * Foydalanuvchining barcha ishlatilmagan email tasdiqlash tokenlarini bekor qiladi.

     * Entity o'zgarishlari tranzaksiya yakunida
     * JPA Dirty Checking orqali saqlanadi.
     */
    private void invalidateTokens(Long userId) {
        OffsetDateTime now = OffsetDateTime.now();
        tokenRepository.findAllByUserIdAndUsedAtIsNull(userId).forEach(token -> token.setUsedAt(now));
    }

    private BusinessRuleException invalidToken() {

        return new BusinessRuleException(AuthMessages.text("auth.error.email.token"));
    }
}