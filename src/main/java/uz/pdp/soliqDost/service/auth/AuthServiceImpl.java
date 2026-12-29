package uz.pdp.soliqDost.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.dto.auth.RegisterForm;
import uz.pdp.soliqDost.dto.auth.PhoneNumberFormat;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.service.auth.api.AuthService;

import java.util.Locale;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;

    @Override
    public void register(RegisterForm form) {

        passwordPolicy.validate(form.getPassword());

        String email = blankToNull(form.getEmail());
        String phone = blankToNull(form.getPhone());
        String username = form.getUsername().trim();

        if (email != null) {
            email = email.toLowerCase(Locale.ROOT);
        }

        // Formani chetlab o'tgan service chaqiruvlarida ham telefon formati tekshiriladi.
        if (!PhoneNumberFormat.isValid(phone)) {
            throw new BusinessRuleException(AuthMessages.text("auth.error.phone.format"));
        }

        if (email == null && phone == null) {
            throw new BusinessRuleException(
                    AuthMessages.text("auth.error.contact.required")
            );
        }

        if (userRepository.existsByUsername(username)) {
            throw new BusinessRuleException(
                    AuthMessages.text("auth.error.username.taken")
            );
        }

        if (email != null && userRepository.existsByEmail(email)) {
            throw new BusinessRuleException(
                    AuthMessages.text("auth.error.email.taken")
            );
        }

        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new BusinessRuleException(
                    AuthMessages.text("auth.error.phone.taken")
            );
        }

        User user = new User();
        user.setEmail(email);
        user.setPhone(phone);
        user.setUsername(username);
        user.setFullName(form.getFullName());
        user.setPasswordHash(
                passwordEncoder.encode(form.getPassword())
        );

        userRepository.save(user);
    }

    private String blankToNull(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}