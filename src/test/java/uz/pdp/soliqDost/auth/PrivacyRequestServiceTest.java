package uz.pdp.soliqDost.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import uz.pdp.soliqDost.domain.entity.BaseEntity;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequest;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequestType;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.repository.auth.PrivacyRequestRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.service.auth.PrivacyRequestServiceImpl;
import uz.pdp.soliqDost.exception.IncorrectCurrentPasswordException;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Maxfiylik service'ining DB'siz testlari: so'rov egaligi, joriy parol,
 * takroriy so'rovlar, audit va eksport maydonlarining xavfsizligi.
 * Repository'lar JDK dynamic proxy bilan taqlid qilinadi, yangi dependency yo'q.
 */
class PrivacyRequestServiceTest {

    private static final String PASSWORD = "ExamplePassword123";
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final List<PrivacyRequest> requests = new ArrayList<>();
    private final List<String> audit = new ArrayList<>();
    private PrivacyRequestServiceImpl service;
    private User first;

    @BeforeEach
    void setUp() {
        first = user(1L, "ali");
        User second = user(2L, "vali");
        Map<Long, User> users = Map.of(1L, first, 2L, second);

        UserRepository userRepository = (UserRepository) Proxy.newProxyInstance(UserRepository.class.getClassLoader(),
                new Class<?>[]{UserRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "findById", "findByIdForUpdate" -> Optional.ofNullable(users.get(args[0]));
                    default -> throw new UnsupportedOperationException(method.getName());
                });

        PrivacyRequestRepository requestRepository = (PrivacyRequestRepository) Proxy.newProxyInstance(
                PrivacyRequestRepository.class.getClassLoader(), new Class<?>[]{PrivacyRequestRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByUserIdAndTypeAndStatus" -> requests.stream()
                            .filter(item -> item.getUserId().equals(args[0]) && item.getType() == args[1] && item.getStatus() == args[2])
                            .findFirst();
                    case "findTop20ByUserIdOrderByIdDesc" -> requests.stream()
                            .filter(item -> item.getUserId().equals(args[0])).toList();
                    case "save" -> {
                        PrivacyRequest item = (PrivacyRequest) args[0];
                        setId(item, (long) requests.size() + 1);
                        requests.add(item);
                        yield item;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });

        AuditLogService auditLogService = new AuditLogService(null) {
            @Override
            public void log(Long actorId, String action, String entity, String entityId, String ip) {
                audit.add(action);
            }
        };

        service = new PrivacyRequestServiceImpl(userRepository, requestRepository, encoder, auditLogService);
    }

    @Test
    void deletionIsARequestAndDoesNotDeleteAccount() {
        assertTrue(service.requestDeletion(1L, PASSWORD, "127.0.0.1"));
        assertTrue(first.isEnabled());
        assertEquals(PrivacyRequestType.DELETE_ACCOUNT, service.getRequests(1L).getFirst().type());
        assertEquals(List.of("ACCOUNT_DELETION_REQUESTED"), audit);
    }

    @Test
    void duplicatePendingRequestsAreNotCreatedOrAuditedTwice() {
        assertTrue(service.requestExport(1L, PASSWORD, "127.0.0.1"));
        assertFalse(service.requestExport(1L, PASSWORD, "127.0.0.1"));
        assertEquals(1, requests.size());
        assertEquals(List.of("DATA_EXPORT_REQUESTED"), audit);
    }

    @Test
    void historyDoesNotReturnAnotherUsersRequests() {
        service.requestDeletion(1L, PASSWORD, "127.0.0.1");
        service.requestExport(2L, PASSWORD, "127.0.0.1");
        assertEquals(List.of(PrivacyRequestType.DELETE_ACCOUNT), service.getRequests(1L).stream().map(item -> item.type()).toList());
        assertEquals(List.of(PrivacyRequestType.EXPORT_DATA), service.getRequests(2L).stream().map(item -> item.type()).toList());
    }

    @Test
    void wrongPasswordCannotCreateOrExport() {
        assertThrows(IncorrectCurrentPasswordException.class, () -> service.requestDeletion(1L, "wrong", null));
        assertThrows(IncorrectCurrentPasswordException.class, () -> service.exportProfile(1L, "wrong", null));
        assertTrue(requests.isEmpty());
        assertTrue(audit.isEmpty());
    }

    @Test
    void inactiveAccountCannotRequestExport() {
        first.setEnabled(false);
        assertThrows(BusinessRuleException.class, () -> service.requestExport(1L, PASSWORD, null));
        assertTrue(requests.isEmpty());
    }

    @Test
    void exportedJsonContainsOnlyAllowedProfileFields() throws Exception {
        JsonNode json = new ObjectMapper().valueToTree(service.exportProfile(1L, PASSWORD, "127.0.0.1"));
        assertEquals("ali", json.get("username").asText());
        assertEquals("ali@example.test", json.get("email").asText());
        assertFalse(json.has("passwordHash"));
        assertFalse(json.has("mfaSecret"));
        assertFalse(json.has("failedAttempts"));
        assertFalse(json.has("lockedUntil"));
        assertEquals(List.of("PROFILE_DATA_EXPORTED"), audit);
    }

    private User user(Long id, String username) {
        User user = new User();
        setId(user, id);
        user.setUsername(username);
        user.setFullName(username);
        user.setPasswordHash(encoder.encode(PASSWORD));
        user.setEmail(username + "@example.test");
        user.setMfaSecret("encrypted-secret-for-test");
        return user;
    }

    private void setId(BaseEntity entity, Long id) {
        try {
            Field field = BaseEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
