package uz.pdp.soliqDost.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequest;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequestStatus;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequestType;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.auth.PrivacyRequestDto;
import uz.pdp.soliqDost.dto.auth.ProfileExportDto;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.exception.NotFoundException;
import uz.pdp.soliqDost.repository.auth.PrivacyRequestRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.exception.IncorrectCurrentPasswordException;
import uz.pdp.soliqDost.service.auth.api.PrivacyRequestService;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Maxfiylik so'rovlarini va profil eksportini boshqaruvchi biznes service.
 *
 * Sezgir amallar oldidan faol hisob va joriy parol tekshiriladi. User
 * yozuvini tranzaksiya ichida bloklash bitta foydalanuvchidan bir vaqtda
 * kelgan so'rovlarni ketma-ket bajaradi. Ochiq so'rov bo'lsa, yangi
 * so'rov yaratilmaydi; shu qoida DB unique indeksi bilan ham himoyalangan.
 *
 * Hisob darhol o'chirilmaydi. To'liq ma'lumotlar eksporti ham boshqa
 * modullar bilan muvofiqlashtirish uchun so'rov sifatida saqlanadi.
 * Profil JSON eksportida esa faqat ruxsat etilgan maydonlar beriladi.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class PrivacyRequestServiceImpl implements PrivacyRequestService {

    private final UserRepository userRepository;
    private final PrivacyRequestRepository privacyRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<PrivacyRequestDto> getRequests(Long userId) {
        requireActive(userRepository.findById(userId).orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound"))));
        return privacyRequestRepository.findTop20ByUserIdOrderByIdDesc(userId).stream()
                .map(request -> new PrivacyRequestDto(request.getId(), request.getType(), request.getStatus(), request.getCreatedAt()))
                .toList();
    }

    @Override
    public boolean requestDeletion(Long userId, String currentPassword, String ip) {
        return createRequest(userId, currentPassword, PrivacyRequestType.DELETE_ACCOUNT, ip);
    }

    @Override
    public boolean requestExport(Long userId, String currentPassword, String ip) {
        return createRequest(userId, currentPassword, PrivacyRequestType.EXPORT_DATA, ip);
    }

    private boolean createRequest(Long userId, String currentPassword, PrivacyRequestType type, String ip) {
        verifyPassword(userId, currentPassword);

        if (privacyRequestRepository.findByUserIdAndTypeAndStatus(userId, type, PrivacyRequestStatus.PENDING).isPresent()) {
            return false;
        }

        PrivacyRequest saved = privacyRequestRepository.save(new PrivacyRequest(userId, type));
        String action = type == PrivacyRequestType.DELETE_ACCOUNT ? "ACCOUNT_DELETION_REQUESTED" : "DATA_EXPORT_REQUESTED";
        auditLogService.log(userId, action, "PrivacyRequest", saved.getId().toString(), ip);
        return true;
    }

    @Override
    public ProfileExportDto exportProfile(Long userId, String currentPassword, String ip) {
        User user = verifyPassword(userId, currentPassword);
        ProfileExportDto data = new ProfileExportDto(user.getId(), user.getUsername(), user.getFullName(),
                user.getEmail(), user.getPhone(), user.getLocale(), user.getRole().name(),
                user.getEmail() != null && user.getEmailVerifiedAt() != null, user.isMfaEnabled(),
                iso(user.getCreatedAt()), iso(user.getUpdatedAt()));

        auditLogService.log(userId, "PROFILE_DATA_EXPORTED", "User", userId.toString(), ip);
        return data;
    }

    /** Joriy parol tekshiriladi; parol yoki xesh auditga yozilmaydi. */
    private User verifyPassword(Long userId, String currentPassword) {
        User user = requireActive(userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException(AuthMessages.text("auth.error.user.notfound"))));

        if (currentPassword == null || currentPassword.isBlank()
                || currentPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new IncorrectCurrentPasswordException();
        }
        return user;
    }

    private User requireActive(User user) {
        if (!user.isEnabled()) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.account.inactive"));
        }
        return user;
    }

    private String iso(Instant instant) {
        return instant == null ? null : instant.toString();
    }
}
