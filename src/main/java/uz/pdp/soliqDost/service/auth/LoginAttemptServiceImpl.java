package uz.pdp.soliqDost.service.auth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.service.auth.api.LoginAttemptService;

import java.time.Duration;
import java.time.OffsetDateTime;

/**
 * Login paroli xato kiritilganda DB'dagi hisoblagichni tranzaksiya ichida
 * yangilaydi. Har beshinchi xato urinish bloklashga olib keladi.
 * Ketma-ket bloklash muddati 15, 30, 45 va ko'pi bilan 60 daqiqa;
 * muvaffaqiyatli parol tekshiruvi hisoblagichni nollaydi.
 */
@Service
@Transactional
public class LoginAttemptServiceImpl implements LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration ATTEMPT_DURATION = Duration.ofMinutes(15);
    private static final int MAX_LOCK_MULTIPLIER = 4;

    private final UserRepository userRepository;

    public LoginAttemptServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void loginFailed(String username) {
        userRepository.findByUsernameForUpdate(username).ifPresent(user -> {
            OffsetDateTime now = OffsetDateTime.now();
            if (user.getLockedUntil() != null) {
                if (user.getLockedUntil().isAfter(now)) {
                    return;
                }
                user.setLockedUntil(null);
                // Eng katta bloklash muddatidan keyin ham har 5 urinish hisoblanadi.
                if (user.getFailedAttempts() >= MAX_ATTEMPTS * MAX_LOCK_MULTIPLIER) {
                    user.setFailedAttempts(MAX_ATTEMPTS * (MAX_LOCK_MULTIPLIER - 1));
                }
            }

            int attempts = Math.max(0, user.getFailedAttempts()) + 1;
            user.setFailedAttempts(attempts);
            if (attempts % MAX_ATTEMPTS == 0) {
                int multiplier = Math.min(MAX_LOCK_MULTIPLIER, attempts / MAX_ATTEMPTS);
                user.setLockedUntil(now.plus(ATTEMPT_DURATION.multipliedBy(multiplier)));
            }

            userRepository.save(user);
        });
    }

    @Override
    public void loginSucceeded(String username) {
        userRepository.findByUsernameForUpdate(username).ifPresent(user -> {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        });
    }
}
