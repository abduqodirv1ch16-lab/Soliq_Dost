package uz.pdp.soliqDost.repository.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.pdp.soliqDost.domain.entity.ledger.Category;
import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("""
            SELECT c FROM Category c
            WHERE (c.systemFlag = true OR c.ownerUserId = :userId)
              AND (:type IS NULL OR c.type = :type)
            ORDER BY c.systemFlag DESC, c.name ASC
            """)
    List<Category> findAvailableForUser(@Param("userId") Long userId,
                                        @Param("type") TransactionType type);

    @Query("""
            SELECT c FROM Category c
            WHERE c.id = :id
              AND (c.systemFlag = true OR c.ownerUserId = :userId)
            """)
    Optional<Category> findAccessibleById(@Param("id") Long id,
                                          @Param("userId") Long userId);
}