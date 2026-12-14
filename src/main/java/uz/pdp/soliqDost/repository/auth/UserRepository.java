package uz.pdp.soliqDost.repository.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.pdp.soliqDost.domain.entity.auth.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

     Optional<User> findByUsername(String username);
     boolean existsByUsername(String username);
     boolean existsByEmail(String email);
     boolean existsByPhone(String phone);

}
