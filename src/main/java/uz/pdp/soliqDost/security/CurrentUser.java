package uz.pdp.soliqDost.security;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import uz.pdp.soliqDost.common.AuthenticatedUser;
import uz.pdp.soliqDost.exception.BusinessRuleException;

import java.util.Optional;
@Component
public class CurrentUser {
    public Optional<Authentication> getAuthentication() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication()).filter(Authentication::isAuthenticated);
    }
    public Optional<String> username() {
        return getAuthentication().map(Authentication::getName);
    }


    public Optional<Long> id() {
        return getAuthentication()
                .map(Authentication::getPrincipal)
                .filter(AuthenticatedUser.class::isInstance)
                .map(p -> ((AuthenticatedUser) p).getId());
    }

    public Long requireId() {
        return id().orElseThrow(() -> new BusinessRuleException("Foydalanuvchi aniqlanmadi"));
    }


}
