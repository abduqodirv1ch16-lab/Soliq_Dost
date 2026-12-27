package uz.pdp.soliqDost.auth;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.dto.auth.PrivacyRequestForm;
import uz.pdp.soliqDost.dto.auth.RequiredMfaSetupForm;

import static org.junit.jupiter.api.Assertions.*;

/** Sezgir privacy amallari va majburiy 2FA formasidagi @Valid qoidalari. */
class PrivacyAndMfaFormTest {

    @Test
    void privacyRequiresCurrentPassword() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            PrivacyRequestForm form = new PrivacyRequestForm();
            assertFalse(factory.getValidator().validate(form).isEmpty());
            form.setCurrentPassword("ExamplePassword123");
            assertTrue(factory.getValidator().validate(form).isEmpty());
        }
    }

    @Test
    void mfaSetupRequiresPasswordAndSixDigitCode() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            RequiredMfaSetupForm form = new RequiredMfaSetupForm();
            form.setCurrentPassword("ExamplePassword123");
            form.setCode("bad");
            assertFalse(factory.getValidator().validate(form).isEmpty());
            form.setCode("012345");
            assertTrue(factory.getValidator().validate(form).isEmpty());
        }
    }
}
