package uz.pdp.soliqDost.service.auth.api;

import uz.pdp.soliqDost.dto.auth.ContactDto;

public interface UserContactService {

    ContactDto getContact(Long userId);
}
