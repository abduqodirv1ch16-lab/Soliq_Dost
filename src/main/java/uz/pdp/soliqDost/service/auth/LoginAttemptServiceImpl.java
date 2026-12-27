package uz.pdp.soliqDost.service.auth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.service.auth.api.LoginAttemptService;

import java.time.Duration;
import java.time.OffsetDateTime;

@Service
@Transactional
public class LoginAttemptServiceImpl implements LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration ATTEMPT_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;

    public LoginAttemptServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void loginFailed(String username) {
        userRepository.findByUsernameForUpdate(username).ifPresent(user -> {
            OffsetDateTime now = OffsetDateTime.now();
            if (user.getLockedUntil() != null && user.getLockedUntil().isBefore(now)) {
                user.setFailedAttempts(0);
                user.setLockedUntil(null);
            }

            user.setFailedAttempts(user.getFailedAttempts() + 1);

            if (user.getFailedAttempts() >= MAX_ATTEMPTS) {
                user.setLockedUntil(now.plus(ATTEMPT_DURATION));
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
