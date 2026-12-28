package uz.pdp.soliqDost.service.auth;

import org.springframework.stereotype.Component;
import uz.pdp.soliqDost.exception.BusinessRuleException;

import java.nio.charset.StandardCharsets;

@Component
public class PasswordPolicy {

    private static final int MIN_LENGTH = 10;
    private static final int MAX_BYTES = 72;

    public void validate(String password) {

        if (password == null || password.isBlank()) {
            throw new BusinessRuleException(
                    AuthMessages.text("auth.error.password.required")
            );
        }

        if (password.length() < MIN_LENGTH) {
            throw new BusinessRuleException(
                    AuthMessages.text("auth.error.password.min")
            );
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new BusinessRuleException(
                    AuthMessages.text("auth.error.password.long")
            );
        }
    }
}