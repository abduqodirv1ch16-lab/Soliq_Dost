package uz.pdp.soliqDost.service.business;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.domain.entity.business.Business;
import uz.pdp.soliqDost.dto.business.BusinessCreateDto;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.repository.business.BusinessRepository;
import uz.pdp.soliqDost.service.business.api.BusinessService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessServiceImpl implements BusinessService {

    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;

    @Override
    public Business create(BusinessCreateDto dto, Long ownerId) {

        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Business business = new Business();
        business.setOwner(owner);
        business.setStir(dto.getStir());
        business.setName(dto.getName());
        business.setRegion(dto.getRegion());
        business.setActivityType(dto.getActivityType());
        business.setEmployeeCount(dto.getEmployeeCount());
        business.setAnnualTurnover(dto.getAnnualTurnover());

        return businessRepository.save(business);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Business> findAll(Long ownerId) {
        return businessRepository.findAllByOwnerId(ownerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Business findById(Long id, Long ownerId) {
        return businessRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new RuntimeException("Business not found"));
    }

    @Override
    public Business update(Long id, BusinessCreateDto dto, Long ownerId) {

        Business business = findById(id, ownerId);

        business.setName(dto.getName());
        business.setStir(dto.getStir());
        business.setRegion(dto.getRegion());
        business.setActivityType(dto.getActivityType());
        business.setEmployeeCount(dto.getEmployeeCount());
        business.setAnnualTurnover(dto.getAnnualTurnover());

        return businessRepository.save(business);
    }

    @Override
    public void delete(Long id, Long ownerId) {
        Business business = findById(id, ownerId);
        businessRepository.delete(business);
    }
}


