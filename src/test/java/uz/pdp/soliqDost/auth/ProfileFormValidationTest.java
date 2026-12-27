package uz.pdp.soliqDost.auth;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.dto.auth.ProfileForm;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Profilni yangilash formasidagi validatsiya qoidalarini tekshiruvchi unit testlar.
 *
 * To'g'ri profil ma'lumotlari, ism-familiya, email formati va ruxsat etilgan tillar tekshiriladi.
 */


class ProfileFormValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void validProfileShouldBeAccepted() {

        ProfileForm form = validForm();

        assertTrue(validator.validate(form).isEmpty());
    }

    @Test
    void blankFullNameShouldBeRejected() {

        ProfileForm form = validForm();
        form.setFullName("");

        assertFalse(validator.validate(form).isEmpty());
    }

    @Test
    void invalidEmailShouldBeRejected() {

        ProfileForm form = validForm();
        form.setEmail("incorrect-email");

        assertFalse(validator.validate(form).isEmpty());
    }

    @Test
    void unsupportedLocaleShouldBeRejected() {

        ProfileForm form = validForm();
        form.setLocale("unknown");

        assertFalse(validator.validate(form).isEmpty());
    }

    private ProfileForm validForm() {

        ProfileForm form = new ProfileForm();

        form.setFullName("Ali Karimov");
        form.setEmail("ali@example.com");
        form.setPhone("+998901234567");
        form.setLocale("uz");

        return form;
    }
}