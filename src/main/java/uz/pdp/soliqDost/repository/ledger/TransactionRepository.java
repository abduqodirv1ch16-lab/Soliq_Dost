package uz.pdp.soliqDost.repository.ledger;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.pdp.soliqDost.domain.entity.ledger.Transaction;
import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByIdAndBusinessIdAndDeletedAtIsNull(Long id, Long businessId);

    @Query("""
            SELECT t FROM Transaction t
            JOIN FETCH t.category c
            WHERE t.businessId = :businessId
              AND t.deletedAt IS NULL
              AND (:fromDate IS NULL OR t.date >= :fromDate)
              AND (:toDate IS NULL OR t.date <= :toDate)
              AND (:type IS NULL OR t.type = :type)
              AND (:categoryId IS NULL OR c.id = :categoryId)
            """)
    Page<Transaction> searchTransactions(@Param("businessId") Long businessId,
                                         @Param("fromDate") LocalDate fromDate,
                                         @Param("toDate") LocalDate toDate,
                                         @Param("type") TransactionType type,
                                         @Param("categoryId") Long categoryId,
                                         Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.businessId = :businessId
              AND t.deletedAt IS NULL
              AND t.type = :type
              AND t.date >= :fromDate
              AND t.date <= :toDate
            """)
    BigDecimal sumByBusinessAndTypeAndPeriod(@Param("businessId") Long businessId,
                                             @Param("type") TransactionType type,
                                             @Param("fromDate") LocalDate fromDate,
                                             @Param("toDate") LocalDate toDate);
}