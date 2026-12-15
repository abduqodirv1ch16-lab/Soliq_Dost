package uz.pdp.soliqDost.repository.business;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.pdp.soliqDost.domain.entity.business.Business;

import java.util.List;
import java.util.Optional;

public interface BusinessRepository
        extends JpaRepository<Business, Long> {

    List<Business> findAllByOwnerId(Long ownerId);

    Optional<Business> findByIdAndOwnerId(Long id, Long ownerId);

}