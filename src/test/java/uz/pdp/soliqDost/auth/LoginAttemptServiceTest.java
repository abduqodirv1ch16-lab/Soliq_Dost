package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.service.auth.LoginAttemptServiceImpl;

import java.lang.reflect.Proxy;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Login bloklash siyosatini DB'siz tekshiradi: 5 ta xato urinish,
 * bloklangan hisobga qayta urinish, keyingi bloklash muddati va reset.
 */
class LoginAttemptServiceTest {

    private final User user = new User();
    private final UserRepository repository = (UserRepository) Proxy.newProxyInstance(UserRepository.class.getClassLoader(),
            new Class<?>[]{UserRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                case "findByUsernameForUpdate" -> Optional.of(user);
                case "save" -> args[0];
                default -> throw new UnsupportedOperationException(method.getName());
            });
    private final LoginAttemptServiceImpl service = new LoginAttemptServiceImpl(repository);

    @Test
    void fifthFailureLocksForFifteenMinutes() {
        attempt(4);
        assertNull(user.getLockedUntil());
        attempt(1);
        assertEquals(5, user.getFailedAttempts());
        assertTrue(user.getLockedUntil().isAfter(OffsetDateTime.now().plusMinutes(14)));
        assertTrue(user.getLockedUntil().isBefore(OffsetDateTime.now().plusMinutes(16)));
    }

    @Test
    void activeLockIsNotExtendedByFurtherFailures() {
        attempt(5);
        OffsetDateTime originalLock = user.getLockedUntil();
        attempt(1);
        assertEquals(originalLock, user.getLockedUntil());
        assertEquals(5, user.getFailedAttempts());
    }

    @Test
    void consecutiveRoundsIncreaseLockDuration() {
        attempt(5);
        user.setLockedUntil(OffsetDateTime.now().minusSeconds(1));
        attempt(4);
        assertNull(user.getLockedUntil());
        attempt(1);
        assertEquals(10, user.getFailedAttempts());
        assertTrue(user.getLockedUntil().isAfter(OffsetDateTime.now().plusMinutes(29)));
        assertTrue(user.getLockedUntil().isBefore(OffsetDateTime.now().plusMinutes(31)));
    }

    @Test
    void successfulPasswordCheckResetsCounterAndLock() {
        attempt(5);
        service.loginSucceeded("ali");
        assertNull(user.getLockedUntil());
        assertEquals(0, user.getFailedAttempts());
    }

    private void attempt(int count) {
        for (int i = 0; i < count; i++) service.loginFailed("ali");
    }
}
