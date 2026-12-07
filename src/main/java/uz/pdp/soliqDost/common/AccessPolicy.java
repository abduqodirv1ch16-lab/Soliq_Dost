package uz.pdp.soliqDost.common;
public interface AccessPolicy {
    boolean canAccessBusiness(Long userId, Long businessId);
}
