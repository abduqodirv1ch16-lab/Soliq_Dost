package uz.pdp.soliqDost.accountant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import uz.pdp.soliqDost.common.Role;
import uz.pdp.soliqDost.domain.entity.BaseEntity;
import uz.pdp.soliqDost.domain.entity.accountant.AccountantAccess;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.accountant.AccountantBusinessDto;
import uz.pdp.soliqDost.dto.accountant.AccountantClientDto;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.repository.accountant.AccountantAccessRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.security.BusinessAccessChecker;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.accountant.AccountantAccessPolicy;
import uz.pdp.soliqDost.service.accountant.AccountantAccessServiceImpl;
import uz.pdp.soliqDost.service.accountant.AccountantBusinessLookup;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DB'siz M10 service/policy testlari. JDK proxy repository'lari va test
 * adapteri haqiqiy service'ga uzatiladi: audit, rol, egalik, IDOR,
 * takroriy grant va revoke'dan keyingi access tekshiruvlari tekshiriladi.
 *
 * SQL bloklari va unique indeks real PostgreSQL'da alohida sinovdan o'tadi.
 */
class AccountantAccessServiceTest {

    private final List<AccountantAccess> accesses = new ArrayList<>();
    private final List<String> audit = new ArrayList<>();
    private final Map<Long, Long> businessOwners = Map.of(10L, 1L, 20L, 2L, 30L, 1L);
    private Long actorId;
    private User accountant;
    private User owner;
    private AccountantAccessServiceImpl service;
    private AccountantAccessPolicy policy;
    private BusinessAccessChecker checker;

    @BeforeEach
    void setUp() {
        owner = user(1L, "owner", Role.USER);
        User secondOwner = user(2L, "other_owner", Role.USER);
        accountant = user(3L, "accountant", Role.ACCOUNTANT);
        User otherAccountant = user(4L, "other_accountant", Role.ACCOUNTANT);
        User admin = user(5L, "admin", Role.ADMIN);
        actorId = 1L;

        Map<Long, User> users = Map.of(1L, owner, 2L, secondOwner, 3L, accountant,
                4L, otherAccountant, 5L, admin);

        UserRepository userRepository = (UserRepository) Proxy.newProxyInstance(
                UserRepository.class.getClassLoader(), new Class<?>[]{UserRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> Optional.ofNullable(users.get(args[0]));
                    case "findByUsername" -> users.values().stream()
                            .filter(user -> user.getUsername().equals(args[0])).findFirst();
                    case "findAllById" -> {
                        Collection<?> ids = (Collection<?>) args[0];
                        yield users.values().stream().filter(user -> ids.contains(user.getId())).toList();
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });

        AccountantAccessRepository accessRepository = (AccountantAccessRepository) Proxy.newProxyInstance(
                AccountantAccessRepository.class.getClassLoader(), new Class<?>[]{AccountantAccessRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "existsByAccountantIdAndBusinessIdAndRevokedAtIsNull" -> accesses.stream()
                            .anyMatch(a -> a.isActive() && a.getAccountantId().equals(args[0])
                                    && a.getBusinessId().equals(args[1]));
                    case "findByAccountantIdAndRevokedAtIsNullOrderByGrantedAtDesc" -> accesses.stream()
                            .filter(a -> a.isActive() && a.getAccountantId().equals(args[0])).toList();
                    case "findByBusinessIdInAndRevokedAtIsNullOrderByGrantedAtDesc" -> accesses.stream()
                            .filter(a -> a.isActive() && ((Collection<?>) args[0]).contains(a.getBusinessId())).toList();
                    case "findBusinessIdByAccessId" -> accesses.stream()
                            .filter(a -> a.getId().equals(args[0])).map(AccountantAccess::getBusinessId).findFirst();
                    case "findByIdForUpdate" -> accesses.stream()
                            .filter(a -> a.getId().equals(args[0])).findFirst();
                    case "saveAndFlush" -> {
                        AccountantAccess access = (AccountantAccess) args[0];
                        if (access.getId() == null) {
                            setId(access, (long) accesses.size() + 1);
                            accesses.add(access);
                        }
                        yield access;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });

        AccountantBusinessLookup lookup = new AccountantBusinessLookup() {
            @Override
            public List<AccountantBusinessDto> findOwnedBusinesses(Long ownerId) {
                return businessOwners.entrySet().stream().filter(entry -> ownerId.equals(entry.getValue()))
                        .map(entry -> new AccountantBusinessDto(entry.getKey(), "Biznes " + entry.getKey())).toList();
            }

            @Override
            public List<AccountantBusinessDto> findBusinessesByIds(Collection<Long> businessIds) {
                return businessIds.stream().filter(businessOwners::containsKey)
                        .map(id -> new AccountantBusinessDto(id, "Biznes " + id)).toList();
            }

            @Override
            public boolean lockOwnedBusiness(Long ownerId, Long businessId) {
                return ownerId.equals(businessOwners.get(businessId));
            }
        };

        CurrentUser currentUser = new CurrentUser() {
            @Override
            public Long requireId() {
                return actorId;
            }
        };

        AuditLogService auditService = new AuditLogService(null) {
            @Override
            public void log(Long actorId, String action, String entity, String entityId, String ip) {
                audit.add(actorId + ":" + action + ":" + entityId);
            }
        };

        service = new AccountantAccessServiceImpl(currentUser, userRepository, accessRepository, lookup, auditService);
        policy = new AccountantAccessPolicy(userRepository, accessRepository);
        checker = new BusinessAccessChecker(List.of(policy));
    }

    @Test
    void ownerCanGrantAndAccountantCanOnlySeeGrantedBusinesses() {
        assertFalse(policy.canAccessBusiness(3L, 10L));
        service.grant(10L, "accountant", null);
        service.grant(30L, "accountant", null);
        actorId = 2L;
        service.grant(20L, "other_accountant", null);

        actorId = 3L;
        List<Long> clients = service.getClients(null).stream().map(AccountantClientDto::businessId).toList();
        assertEquals(2, clients.size());
        assertTrue(clients.containsAll(List.of(10L, 30L)));
        assertFalse(clients.contains(20L));
        assertTrue(policy.canAccessBusiness(3L, 10L));
        assertFalse(policy.canAccessBusiness(3L, 20L));
        assertFalse(policy.canAccessBusiness(4L, 10L));
        assertTrue(audit.contains("3:ACCOUNTANT_CLIENTS_VIEWED:null"));
        assertTrue(audit.contains("1:ACCOUNTANT_ACCESS_GRANTED:1"));
    }

    @Test
    void grantForSomeoneElsesBusinessAndUnknownBusinessAreDenied() {
        assertThrows(AccessDeniedException.class, () -> service.grant(20L, "accountant", null));
        assertThrows(AccessDeniedException.class, () -> service.grant(999L, "accountant", null));
        assertTrue(accesses.isEmpty());
        assertTrue(audit.isEmpty());
    }

    @Test
    void ownerPageHasOnlyOwnBusinessesAndAccesses() {
        service.grant(10L, "accountant", null);
        actorId = 2L;
        service.grant(20L, "other_accountant", null);
        actorId = 1L;

        var page = service.getAccessPage(null);
        assertEquals(2, page.businesses().size());
        assertEquals(List.of(10L), page.accesses().stream().map(a -> a.businessId()).toList());
    }

    @Test
    void duplicateGrantDoesNotCreateSecondRecordOrAudit() {
        service.grant(10L, "accountant", null);
        assertThrows(BusinessRuleException.class, () -> service.grant(10L, " accountant ", null));
        assertEquals(1, accesses.size());
        assertEquals(1, audit.size());
    }

    @Test
    void recipientMustBeEnabledAccountantButMaySetUpMfaLater() {
        assertThrows(BusinessRuleException.class, () -> service.grant(10L, "owner", null));
        assertThrows(BusinessRuleException.class, () -> service.grant(10L, "admin", null));
        assertThrows(BusinessRuleException.class, () -> service.grant(10L, "missing", null));
        accountant.setEnabled(false);
        assertThrows(BusinessRuleException.class, () -> service.grant(10L, "accountant", null));
        assertTrue(accesses.isEmpty());

        accountant.setEnabled(true);
        accountant.setMfaEnabled(false);
        service.grant(10L, "accountant", null);
        assertFalse(policy.canAccessBusiness(3L, 10L));
        accountant.setMfaEnabled(true);
        assertTrue(policy.canAccessBusiness(3L, 10L));
    }

    @Test
    void onlyOwnerMayRevokeAndNextAccessCheckFailsImmediately() {
        service.grant(10L, "accountant", null);
        checker.checkAccess(3L, 10L);

        actorId = 2L;
        assertThrows(AccessDeniedException.class, () -> service.revoke(1L, null));
        actorId = 3L;
        assertThrows(AccessDeniedException.class, () -> service.revoke(1L, null));
        assertTrue(policy.canAccessBusiness(3L, 10L));

        actorId = 1L;
        assertTrue(service.revoke(1L, null));
        assertNotNull(accesses.getFirst().getRevokedAt());
        assertFalse(policy.canAccessBusiness(3L, 10L));
        assertThrows(BusinessRuleException.class, () -> checker.checkAccess(3L, 10L));

        actorId = 3L;
        assertTrue(service.getClients(null).isEmpty());
        assertTrue(audit.contains("1:ACCOUNTANT_ACCESS_REVOKED:1"));
    }

    @Test
    void repeatedRevokeIsIdempotentAndRegrantPreservesHistory() {
        service.grant(10L, "accountant", null);
        assertTrue(service.revoke(1L, null));
        var revokedAt = accesses.getFirst().getRevokedAt();
        assertFalse(service.revoke(1L, null));
        assertEquals(revokedAt, accesses.getFirst().getRevokedAt());
        assertEquals(2, audit.size());

        service.grant(10L, "accountant", null);
        assertEquals(2, accesses.size());
        assertFalse(accesses.getFirst().isActive());
        assertTrue(accesses.getLast().isActive());
        assertTrue(policy.canAccessBusiness(3L, 10L));
    }

    @Test
    void roleAndAccountStatusAreRecheckedOnEachAccess() {
        service.grant(10L, "accountant", null);
        accountant.setRole(Role.USER);
        assertFalse(policy.canAccessBusiness(3L, 10L));
        actorId = 3L;
        assertThrows(AccessDeniedException.class, () -> service.getClients(null));

        accountant.setRole(Role.ACCOUNTANT);
        accountant.setEnabled(false);
        assertFalse(policy.canAccessBusiness(3L, 10L));
        assertThrows(AccessDeniedException.class, () -> service.getClients(null));
        accountant.setEnabled(true);
        accountant.setLockedUntil(OffsetDateTime.now().plusMinutes(1));
        assertFalse(policy.canAccessBusiness(3L, 10L));
        accountant.setLockedUntil(null);
        accountant.setMfaEnabled(false);
        assertFalse(policy.canAccessBusiness(3L, 10L));
        assertThrows(AccessDeniedException.class, () -> service.getClients(null));
    }

    @Test
    void rolesCannotUseEachOthersPagesOrGrantEndpoint() {
        assertThrows(AccessDeniedException.class, () -> service.getClients(null));
        actorId = 3L;
        assertThrows(AccessDeniedException.class, () -> service.getAccessPage(null));
        assertThrows(AccessDeniedException.class, () -> service.grant(10L, "other_accountant", null));
        actorId = 5L;
        assertThrows(AccessDeniedException.class, () -> service.getAccessPage(null));
        assertThrows(AccessDeniedException.class, () -> service.getClients(null));
    }

    @Test
    void nullAndInvalidIdsAndUsernameAreRejected() {
        assertFalse(policy.canAccessBusiness(null, 10L));
        assertFalse(policy.canAccessBusiness(3L, null));
        assertFalse(policy.canAccessBusiness(-3L, 10L));
        assertThrows(AccessDeniedException.class, () -> service.grant(null, "accountant", null));
        assertThrows(AccessDeniedException.class, () -> service.revoke(null, null));
        assertThrows(BusinessRuleException.class, () -> service.grant(10L, " ", null));
        assertThrows(BusinessRuleException.class, () -> service.grant(10L, "x".repeat(101), null));
    }

    private static User user(Long id, String username, Role role) {
        User user = new User();
        setId(user, id);
        user.setUsername(username);
        user.setFullName(username);
        user.setRole(role);
        user.setEnabled(true);
        user.setMfaEnabled(role != Role.USER);
        return user;
    }

    private static void setId(BaseEntity entity, Long id) {
        try {
            Field field = BaseEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
