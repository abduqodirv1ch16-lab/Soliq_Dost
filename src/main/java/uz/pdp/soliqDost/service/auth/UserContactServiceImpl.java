package uz.pdp.soliqDost.service.auth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.auth.ContactDto;
import uz.pdp.soliqDost.exception.NotFoundException;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.service.auth.api.UserContactService;

@Service
@Transactional(readOnly = true)
public class UserContactServiceImpl implements UserContactService {

    private final UserRepository userRepository;

    public UserContactServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public ContactDto getContact(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(
                        AuthMessages.text("auth.error.user.notfound")
                ));

        return new ContactDto(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                null,
                user.getLocale()
        );
    }
}