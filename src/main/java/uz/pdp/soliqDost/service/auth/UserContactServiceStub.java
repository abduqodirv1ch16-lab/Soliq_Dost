package uz.pdp.soliqDost.service.auth;

import org.springframework.stereotype.Service;
import uz.pdp.soliqDost.dto.auth.ContactDto;
import uz.pdp.soliqDost.service.auth.api.UserContactService;

@Service
public class UserContactServiceStub implements UserContactService {

    @Override
    public ContactDto getContact(Long userId) {
        return new ContactDto(userId, "stub@example.com", null, null, "uz");
    }
}
