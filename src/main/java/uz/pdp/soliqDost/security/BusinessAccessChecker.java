package uz.pdp.soliqDost.security;
import org.springframework.stereotype.Component;
import uz.pdp.soliqDost.common.AccessPolicy;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import java.util.List;
@Component
public class BusinessAccessChecker {
    private final List<AccessPolicy> policies;
    public BusinessAccessChecker(List<AccessPolicy> policies) { this.policies = policies; }
    public void checkAccess(Long userId, Long businessId) {
        boolean allowed = policies.stream().anyMatch(p -> p.canAccessBusiness(userId, businessId));
        if (!allowed) throw new BusinessRuleException("Bu biznesga ruxsatingiz yo'q");
    }
}
