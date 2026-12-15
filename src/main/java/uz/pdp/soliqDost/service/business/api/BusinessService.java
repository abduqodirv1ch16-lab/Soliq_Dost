package uz.pdp.soliqDost.service.business.api;

import uz.pdp.soliqDost.dto.business.BusinessCreateDto;
import uz.pdp.soliqDost.domain.entity.business.Business;

import java.util.List;

public interface BusinessService {

    Business create(BusinessCreateDto dto, Long ownerId);

    List<Business> findAll(Long ownerId);

    Business findById(Long id, Long ownerId);

    Business update(Long id, BusinessCreateDto dto, Long ownerId);

    void delete(Long id, Long ownerId);


}