package uz.pdp.soliqDost.service.accountant;

import org.springframework.stereotype.Component;
import uz.pdp.soliqDost.common.AccessPolicy;
import uz.pdp.soliqDost.common.Role;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.repository.accountant.AccountantAccessRepository;
import uz.pdp.soliqDost.repository.auth.UserRepository;

import java.time.OffsetDateTime;

/**
 * B developerning boshqa modullarga beradigan AccessPolicy implementatsiyasi.
 *
 * BusinessAccessChecker ushbu bean'ni avtomatik topadi. Faol, ACCOUNTANT
 * rolidagi, majburiy 2FA sozlangan hisobga faqat aynan shu biznes uchun
 * bekor qilinmagan ruxsat bo'lsa true qaytaradi. Natija sessiya yoki keshda
 * saqlanmaydi: revoke'dan keyingi tekshiruv darhol ruxsatni rad etadi.
 *
 * Tadbirkor egaligini tekshirish C/A ning alohida policy'siga tegishli.
 * Ushbu metod faqat tekshiradi; audit real amal bajarilgan service'da yoziladi.
 */
@Component
public class AccountantAccessPolicy implements AccessPolicy {

    private final UserRepository userRepository;
    private final AccountantAccessRepository accessRepository;

    public AccountantAccessPolicy(UserRepository userRepository, AccountantAccessRepository accessRepository) {
        this.userRepository = userRepository;
        this.accessRepository = accessRepository;
    }

    @Override
    public boolean canAccessBusiness(Long userId, Long businessId) {
        if (userId == null || userId <= 0 || businessId == null || businessId <= 0) {
            return false;
        }

        return userRepository.findById(userId)
                .filter(AccountantAccessPolicy::canActAsAccountant)
                .map(user -> accessRepository.existsByAccountantIdAndBusinessIdAndRevokedAtIsNull(userId, businessId))
                .orElse(false);
    }

    static boolean canActAsAccountant(User user) {
        return user.getRole() == Role.ACCOUNTANT && user.isMfaEnabled() && isActive(user);
    }

    static boolean isActive(User user) {
        return user.isEnabled() && (user.getLockedUntil() == null || !user.getLockedUntil().isAfter(OffsetDateTime.now()));
    }
}
