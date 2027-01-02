package uz.pdp.soliqDost.service.accountant;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.common.Role;
import uz.pdp.soliqDost.domain.entity.accountant.AccountantAccess;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.accountant.AccountantAccessDto;
import uz.pdp.soliqDost.dto.accountant.AccountantAccessPageDto;
import uz.pdp.soliqDost.dto.accountant.AccountantBusinessDto;
import uz.pdp.soliqDost.dto.accountant.AccountantClientDto;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.repository.accountant.AccountantAccessRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.accountant.api.AccountantAccessService;
import uz.pdp.soliqDost.service.auth.AuthMessages;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tadbirkor ruxsat berishi/bekor qilishi va buxgalter mijozlarini ko'rishi
 * uchun barcha biznes qoidalar shu service'da jamlangan.
 *
 * Controller va service rollarni tekshiradi, joriy hisob DB'dan qayta
 * o'qiladi. Har bir grant/revoke oldidan biznesning haqiqiy egasi tekshiriladi.
 * Bir biznes bo'yicha ketma-ket yozish, faol ruxsat unique indeksi va
 * tranzaksiya takroriy ruxsatlar hamda IDOR'ning oldini oladi.
 *
 * M10 amallari AuditLogService orqali yoziladi; o'zgarish va audit bitta
 * tranzaksiyada bajariladi. Boshqa modullardagi real amallar o'sha service
 * qatlamlarida audit qilinishi kerak.
 */
@Service
@Transactional
public class AccountantAccessServiceImpl implements AccountantAccessService {

    private static final String ENTITY = "AccountantAccess";

    private final CurrentUser currentUser;
    private final UserRepository userRepository;
    private final AccountantAccessRepository accessRepository;
    private final AccountantBusinessLookup businessLookup;
    private final AuditLogService auditLogService;

    public AccountantAccessServiceImpl(CurrentUser currentUser, UserRepository userRepository,
                                       AccountantAccessRepository accessRepository,
                                       AccountantBusinessLookup businessLookup, AuditLogService auditLogService) {
        this.currentUser = currentUser;
        this.userRepository = userRepository;
        this.accessRepository = accessRepository;
        this.businessLookup = businessLookup;
        this.auditLogService = auditLogService;
    }

    @Override
    @PreAuthorize("hasRole('USER')")
    public AccountantAccessPageDto getAccessPage(String ip) {
        User owner = requireActor(Role.USER);
        List<AccountantBusinessDto> businesses = businessLookup.findOwnedBusinesses(owner.getId());

        Map<Long, AccountantBusinessDto> byId = index(businesses);
        List<AccountantAccess> accesses = byId.isEmpty() ? List.of() :
                accessRepository.findByBusinessIdInAndRevokedAtIsNullOrderByGrantedAtDesc(byId.keySet());

        List<Long> accountantIds = accesses.stream().map(AccountantAccess::getAccountantId).distinct().toList();
        Map<Long, User> accountants = accountantIds.isEmpty() ? Map.of() :
                userRepository.findAllById(accountantIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        List<AccountantAccessDto> rows = accesses.stream()
                .filter(access -> byId.containsKey(access.getBusinessId()))
                .filter(access -> accountants.containsKey(access.getAccountantId()))
                .map(access -> new AccountantAccessDto(access.getId(), access.getBusinessId(),
                        byId.get(access.getBusinessId()).name(),
                        accountants.get(access.getAccountantId()).getUsername(), access.getGrantedAt()))
                .toList();

        auditLogService.log(owner.getId(), "ACCOUNTANT_ACCESS_LIST_VIEWED", ENTITY, null, ip);
        return new AccountantAccessPageDto(businesses, rows);
    }

    @Override
    @PreAuthorize("hasRole('USER')")
    public void grant(Long businessId, String accountantUsername, String ip) {
        User owner = requireActor(Role.USER);
        requireOwnedBusiness(owner.getId(), businessId);

        // Bean Validation'dan tashqari ichki service chaqiruvlari ham himoyalanadi.
        String username = accountantUsername == null ? "" : accountantUsername.strip();
        if (username.isBlank() || username.length() > 100) {
            throw rule("auth.accountant.error.username");
        }

        User accountant = userRepository.findByUsername(username)
                .filter(user -> user.getRole() == Role.ACCOUNTANT && user.isEnabled())
                .orElseThrow(() -> rule("auth.accountant.error.not.available"));

        if (accountant.getId().equals(owner.getId())) {
            throw rule("auth.accountant.error.not.available");
        }

        if (accessRepository.existsByAccountantIdAndBusinessIdAndRevokedAtIsNull(accountant.getId(), businessId)) {
            throw rule("auth.accountant.error.duplicate");
        }

        AccountantAccess saved = accessRepository.saveAndFlush(
                new AccountantAccess(accountant.getId(), businessId, Instant.now()));
        auditLogService.log(owner.getId(), "ACCOUNTANT_ACCESS_GRANTED", ENTITY, saved.getId().toString(), ip);
    }

    @Override
    @PreAuthorize("hasRole('USER')")
    public boolean revoke(Long accessId, String ip) {
        User owner = requireActor(Role.USER);
        if (accessId == null || accessId <= 0) throw denied();

        // Begona yoki mavjud bo'lmagan ruxsatga bir xil javob qaytadi.
        Long businessId = accessRepository.findBusinessIdByAccessId(accessId).orElseThrow(this::denied);
        requireOwnedBusiness(owner.getId(), businessId);

        // Grant bilan bir xil tartib: avval biznes, so'ng ruxsat yozuvi bloklanadi.
        AccountantAccess access = accessRepository.findByIdForUpdate(accessId)
                .filter(item -> item.getBusinessId().equals(businessId))
                .orElseThrow(this::denied);

        if (!access.revoke(Instant.now())) return false;

        accessRepository.saveAndFlush(access);
        auditLogService.log(owner.getId(), "ACCOUNTANT_ACCESS_REVOKED", ENTITY, accessId.toString(), ip);
        return true;
    }

    @Override
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public List<AccountantClientDto> getClients(String ip) {
        User accountant = requireActor(Role.ACCOUNTANT);

        List<AccountantAccess> accesses =
                accessRepository.findByAccountantIdAndRevokedAtIsNullOrderByGrantedAtDesc(accountant.getId());
        List<Long> ids = accesses.stream().map(AccountantAccess::getBusinessId).distinct().toList();
        Map<Long, AccountantBusinessDto> businesses = ids.isEmpty() ? Map.of() :
                index(businessLookup.findBusinessesByIds(ids));

        List<AccountantClientDto> clients = accesses.stream()
                .filter(access -> businesses.containsKey(access.getBusinessId()))
                .map(access -> new AccountantClientDto(access.getBusinessId(),
                        businesses.get(access.getBusinessId()).name(), access.getGrantedAt()))
                .toList();

        // Hatto ro'yxat bo'sh bo'lsa ham buxgalterning sahifani ochishi audit qilinadi.
        auditLogService.log(accountant.getId(), "ACCOUNTANT_CLIENTS_VIEWED", ENTITY, null, ip);
        return clients;
    }

    private User requireActor(Role role) {
        Long userId = currentUser.requireId();
        return userRepository.findById(userId)
                .filter(user -> user.getRole() == role && AccountantAccessPolicy.isActive(user))
                .filter(user -> role != Role.ACCOUNTANT || user.isMfaEnabled())
                .orElseThrow(this::denied);
    }

    private void requireOwnedBusiness(Long ownerId, Long businessId) {
        if (businessId == null || businessId <= 0 || !businessLookup.lockOwnedBusiness(ownerId, businessId)) {
            throw denied();
        }
    }

    private Map<Long, AccountantBusinessDto> index(List<AccountantBusinessDto> businesses) {
        return businesses.stream().collect(Collectors.toMap(AccountantBusinessDto::id, Function.identity()));
    }

    private BusinessRuleException rule(String code) {
        return new BusinessRuleException(AuthMessages.text(code));
    }

    private AccessDeniedException denied() {
        return new AccessDeniedException(AuthMessages.text("auth.accountant.error.denied"));
    }
}
