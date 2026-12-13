package uz.pdp.soliqDost.service.auth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;
import uz.pdp.soliqDost.service.auth.api.TwoFactorSettingsService;

@Service
@Transactional
public class TwoFactorSettingsServiceImpl implements TwoFactorSettingsService {

    private final UserRepository userRepository;
    private final TwoFactorService twoFactorService;

    public TwoFactorSettingsServiceImpl(UserRepository userRepository, TwoFactorService twoFactorService) {
        this.userRepository = userRepository;
        this.twoFactorService = twoFactorService;
    }

    @Override
    public void enable(Long userId, String secret, String code) {
        if (twoFactorService.verifyCode(secret, code) == false) {
            throw new BusinessRuleException("Kod noto'g'ri. Qayta urinib ko'ring");
        }
        User user = userRepository.findById(userId).orElseThrow();
        user.setMfaSecret(secret);
        user.setMfaEnabled(true);
        userRepository.save(user);
    }

    @Override
    public void disable(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        user.setMfaEnabled(false);
        user.setMfaSecret(null);
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEnabled(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        return user.isMfaEnabled();
    }
}
