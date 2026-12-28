package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.service.auth.PasswordPolicy;

import static org.junit.jupiter.api.Assertions.*;

/** Parol siyosatining minimum belgi va BCrypt UTF-8 bayt chegaralarini tekshiradi. */
class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void validPasswordIsAccepted() {
        assertDoesNotThrow(() -> policy.validate("ExamplePassword123"));
    }

    @Test
    void blankAndShortPasswordsAreRejected() {
        assertThrows(BusinessRuleException.class, () -> policy.validate(""));
        assertThrows(BusinessRuleException.class, () -> policy.validate("123456789"));
    }

    @Test
    void utf8LimitIsExactlySeventyTwoBytes() {
        assertDoesNotThrow(() -> policy.validate("я".repeat(36)));
        assertThrows(BusinessRuleException.class, () -> policy.validate("я".repeat(37)));
        assertThrows(BusinessRuleException.class, () -> policy.validate("a".repeat(73)));
    }
}
