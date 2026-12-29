package uz.pdp.soliqDost.domain.entity.accountant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import uz.pdp.soliqDost.domain.entity.BaseEntity;

import java.time.Instant;
import java.util.Objects;

/**
 * Tadbirkor tomonidan buxgalterga berilgan biznes ruxsatini ifodalaydi.
 *
 * revokedAt null bo'lsa ruxsat faol. Bekor qilishda yozuv o'chirilmaydi,
 * vaqt belgisi qo'yiladi; keyingi ruxsat alohida yozuv bo'ladi.
 * Boshqa modullarning entity'lariga bog'lanmaslik uchun faqat ID saqlanadi.
 */
@Entity
@Table(name = "accountant_access")
public class AccountantAccess extends BaseEntity {

    @Column(name = "accountant_id", nullable = false, updatable = false)
    private Long accountantId;

    @Column(name = "business_id", nullable = false, updatable = false)
    private Long businessId;

    @Column(name = "granted_at", nullable = false, updatable = false)
    private Instant grantedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected AccountantAccess() {
    }

    public AccountantAccess(Long accountantId, Long businessId, Instant grantedAt) {
        if (accountantId == null || accountantId <= 0 || businessId == null || businessId <= 0) {
            throw new IllegalArgumentException("ID musbat bo'lishi kerak");
        }
        this.accountantId = accountantId;
        this.businessId = businessId;
        this.grantedAt = Objects.requireNonNull(grantedAt);
    }

    public Long getAccountantId() { return accountantId; }
    public Long getBusinessId() { return businessId; }
    public Instant getGrantedAt() { return grantedAt; }
    public Instant getRevokedAt() { return revokedAt; }

    public boolean isActive() {
        return revokedAt == null;
    }

    /**
     * Faol ruxsatni bir marta bekor qiladi.
     * Takroriy so'rov oldingi bekor qilish vaqtini o'zgartirmaydi.
     */
    public boolean revoke(Instant now) {
        if (!isActive()) return false;
        Objects.requireNonNull(now);
        revokedAt = now.isBefore(grantedAt) ? grantedAt : now;
        return true;
    }
}
