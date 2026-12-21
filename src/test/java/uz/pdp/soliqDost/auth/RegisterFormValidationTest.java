package uz.pdp.soliqDost.auth;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.dto.auth.RegisterForm;
import uz.pdp.soliqDost.dto.auth.ValidationOrder;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterFormValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private RegisterForm validForm() {
        RegisterForm form = new RegisterForm();
        form.setUsername("ali123");
        form.setFullName("Ali Valiyev");
        form.setEmail("ali@test.uz");
        form.setPassword("Parol12345!");
        return form;
    }

    private Set<ConstraintViolation<RegisterForm>> validate(RegisterForm form) {
        return validator.validate(form, ValidationOrder.Sequence.class);
    }

    @Test
    void validFormHasNoViolations() {
        assertTrue(validate(validForm()).isEmpty());
    }

    @Test
    void passwordShorterThan10IsRejected() {
        RegisterForm form = validForm();
        form.setPassword("123456789");
        assertEquals(1, validate(form).size());
    }

    @Test
    void passwordOf10CharactersIsAccepted() {
        RegisterForm form = validForm();
        form.setPassword("1234567890");
        assertTrue(validate(form).isEmpty());
    }

    @Test
    void passwordLongerThan72IsRejected() {
        RegisterForm form = validForm();
        form.setPassword("a".repeat(73));
        assertEquals(1, validate(form).size());
    }

    @Test
    void emptyUsernameGivesOnlyOneMessage() {
        RegisterForm form = validForm();
        form.setUsername("");
        Set<ConstraintViolation<RegisterForm>> violations = validate(form);
        assertEquals(1, violations.size());
        assertEquals("Username kiritilishi shart", violations.iterator().next().getMessage());
    }

    @Test
    void invalidEmailIsRejected() {
        RegisterForm form = validForm();
        form.setEmail("abc");
        assertEquals(1, validate(form).size());
    }
}