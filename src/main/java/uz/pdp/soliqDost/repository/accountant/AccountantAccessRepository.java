package uz.pdp.soliqDost.repository.accountant;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.pdp.soliqDost.domain.entity.accountant.AccountantAccess;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Buxgalter ruxsatlari uchun ma'lumotlar bazasi qatlami.
 *
 * Faol ruxsatlar revokedAt IS NULL sharti bilan ajratiladi.
 * Bekor qilishda avval biznes ID aniqlanadi, egalik tekshiriladi,
 * keyin ruxsat yozuvi bloklanib o'qiladi.
 */
public interface AccountantAccessRepository extends JpaRepository<AccountantAccess, Long> {

    boolean existsByAccountantIdAndBusinessIdAndRevokedAtIsNull(Long accountantId, Long businessId);

    List<AccountantAccess> findByAccountantIdAndRevokedAtIsNullOrderByGrantedAtDesc(Long accountantId);

    List<AccountantAccess> findByBusinessIdInAndRevokedAtIsNullOrderByGrantedAtDesc(Collection<Long> businessIds);

    @Query("SELECT a.businessId FROM AccountantAccess a WHERE a.id = :id")
    Optional<Long> findBusinessIdByAccessId(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountantAccess a WHERE a.id = :id")
    Optional<AccountantAccess> findByIdForUpdate(@Param("id") Long id);
}
