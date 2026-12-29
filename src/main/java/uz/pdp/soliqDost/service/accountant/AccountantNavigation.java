package uz.pdp.soliqDost.service.accountant;

import org.springframework.stereotype.Component;
import uz.pdp.soliqDost.security.CurrentUser;

/**
 * M1 profil sahifasiga M10 uchun tegishli havolani chiqarish yordamchisi.
 * Bu faqat navigatsiya; haqiqiy ruxsat controller va service'da tekshiriladi.
 */
@Component
public class AccountantNavigation {

    private final CurrentUser currentUser;

    public AccountantNavigation(CurrentUser currentUser) {
        this.currentUser = currentUser;
    }

    public boolean isOwner() {
        return hasAuthority("ROLE_USER");
    }

    public boolean isAccountant() {
        return hasAuthority("ROLE_ACCOUNTANT");
    }

    private boolean hasAuthority(String authority) {
        return currentUser.getAuthentication()
                .map(auth -> auth.getAuthorities().stream().anyMatch(item -> authority.equals(item.getAuthority())))
                .orElse(false);
    }
}
