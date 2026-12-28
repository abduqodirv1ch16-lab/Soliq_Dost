package uz.pdp.soliqDost.auth;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.dto.auth.ChangePasswordForm;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Profil orqali parolni almashtirish formasining
 * validatsiya qoidalarini tekshiruvchi unit testlar.
 *
 * To'g'ri to'ldirilgan forma qabul qilinishi,
 * joriy parolning majburiyligi, yangi parolning
 * minimal va maksimal uzunligi hamda takroriy
 * parol kiritilishi tekshiriladi.
 *
 * Joriy parolning bazadagi xeshga mosligi va ikki yangi
 * parolning tengligi service qatlamidagi biznes qoidalaridir.
 */
class ChangePasswordFormValidationTest {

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
    void validFormShouldBeAccepted() {
        ChangePasswordForm form = validForm();
        assertTrue(validator.validate(form).isEmpty());
    }

    @Test
    void blankCurrentPasswordShouldBeRejected() {
        ChangePasswordForm form = validForm();
        form.setCurrentPassword("");

        assertTrue(validator.validate(form).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("currentPassword")));
    }

    @Test
    void shortNewPasswordShouldBeRejected() {
        ChangePasswordForm form = validForm();
        form.setNewPassword("12345");

        assertTrue(validator.validate(form).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("newPassword")));
    }

    @Test
    void longNewPasswordShouldBeRejected() {
        ChangePasswordForm form = validForm();
        form.setNewPassword("a".repeat(73));

        assertTrue(validator.validate(form).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("newPassword")));
    }

    @Test
    void blankConfirmPasswordShouldBeRejected() {
        ChangePasswordForm form = validForm();
        form.setConfirmPassword("");

        assertTrue(validator.validate(form).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("confirmPassword")));
    }

    private ChangePasswordForm validForm() {
        ChangePasswordForm form = new ChangePasswordForm();
        form.setCurrentPassword("OldPassword123");
        form.setNewPassword("NewPassword456");
        form.setConfirmPassword("NewPassword456");
        return form;
    }
}
