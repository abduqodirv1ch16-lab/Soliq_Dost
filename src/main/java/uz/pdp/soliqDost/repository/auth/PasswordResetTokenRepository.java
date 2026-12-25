package uz.pdp.soliqDost.repository.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.pdp.soliqDost.domain.entity.auth.PasswordResetToken;

import java.util.List;
import java.util.Optional;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(
            String tokenHash
    );

    List<PasswordResetToken> findAllByUserIdAndUsedAtIsNull(
            Long userId
    );

    Optional<PasswordResetToken> findFirstByUserIdOrderByIdDesc(
            Long userId
    );

    @Query("""
            SELECT t.userId
            FROM PasswordResetToken t
            WHERE t.tokenHash = :hash
            """)

    Optional<Long> findUserIdByTokenHash(
            @Param("hash") String hash
    );
}