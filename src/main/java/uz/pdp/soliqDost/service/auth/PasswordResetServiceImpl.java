package uz.pdp.soliqDost.service.auth;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.pdp.soliqDost.domain.entity.auth.PasswordResetToken;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.auth.ResetPasswordForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.repository.auth.PasswordResetTokenRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.service.auth.api.PasswordResetService;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Objects;

@Service
@Transactional
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final int EXPIRATION_MINUTES = 30;
    private static final int REQUEST_INTERVAL_SECONDS = 60;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final PasswordResetTokenGenerator tokenGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;

    public PasswordResetServiceImpl(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy,
            PasswordResetTokenGenerator tokenGenerator,
            ApplicationEventPublisher eventPublisher,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.tokenGenerator = tokenGenerator;
        this.eventPublisher = eventPublisher;
        this.auditLogService = auditLogService;
    }

    @Override
    public void requestReset(String email) {

        if (email == null || email.isBlank()) {
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailForUpdate(normalizedEmail).orElse(null);

        if (user == null || !user.isEnabled() || user.getEmailVerifiedAt() == null) return;

        boolean recentlyRequested = tokenRepository
                .findFirstByUserIdOrderByIdDesc(user.getId())
                .map(token -> token.getCreatedAt()
                        .isAfter(Instant.now().minusSeconds(REQUEST_INTERVAL_SECONDS))).orElse(false);

        if (recentlyRequested) return;

        invalidateTokens(user.getId());
        String rawToken = tokenGenerator.generateToken();
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(user.getId());
        token.setTokenHash(tokenGenerator.hashToken(rawToken));

        token.setEmailVerifiedAt(user.getEmailVerifiedAt());

        token.setExpiresAt(OffsetDateTime.now().plusMinutes(EXPIRATION_MINUTES));

        tokenRepository.save(token);

        eventPublisher.publishEvent(new PasswordResetRequestedEvent(user.getEmail(), rawToken));
    }

    @Override
    public void resetPassword(String rawToken, ResetPasswordForm form, String ip) {

        if (rawToken == null || !rawToken.matches("[A-Za-z0-9_-]{43}")) {throw invalidToken();}

        if (!Objects.equals(form.getPassword(), form.getConfirmPassword())) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.password.mismatch"));
        }

        passwordPolicy.validate(form.getPassword());

        String tokenHash = tokenGenerator.hashToken(rawToken);

        Long userId = tokenRepository.findUserIdByTokenHash(tokenHash).orElseThrow(this::invalidToken);

        User user = userRepository.findByIdForUpdate(userId).orElseThrow(this::invalidToken);

        PasswordResetToken token = tokenRepository.findByTokenHash(tokenHash).orElseThrow(this::invalidToken);

        if (!token.isValidAt(OffsetDateTime.now()) || !user.isEnabled() || user.getEmailVerifiedAt() == null) {
            throw invalidToken();
        }

        if (!user.getEmailVerifiedAt().toInstant().equals(token.getEmailVerifiedAt().toInstant())) {
            throw invalidToken();
        }

        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));

        user.setFailedAttempts(0);
        user.setLockedUntil(null);

        userRepository.save(user);

        invalidateTokens(userId);

        auditLogService.log(userId, "PASSWORD_RESET", "User", userId.toString(), ip);
    }

    private void invalidateTokens(Long userId) {
        OffsetDateTime now = OffsetDateTime.now();
        tokenRepository.findAllByUserIdAndUsedAtIsNull(userId).forEach(token -> token.setUsedAt(now));
    }

    private BusinessRuleException invalidToken() {
        return new BusinessRuleException(AuthMessages.text("auth.error.reset.token"));
    }
}