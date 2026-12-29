package uz.pdp.soliqDost.auth;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.validation.BeanPropertyBindingResult;
import uz.pdp.soliqDost.dto.auth.MfaSettingsForm;
import uz.pdp.soliqDost.dto.auth.PhoneNumberFormat;
import uz.pdp.soliqDost.dto.auth.ProfileForm;
import uz.pdp.soliqDost.dto.auth.RegisterForm;
import uz.pdp.soliqDost.dto.auth.TotpForm;
import uz.pdp.soliqDost.dto.auth.ValidationOrder;
import uz.pdp.soliqDost.service.auth.AuthMessages;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Telefon va TOTP formalarini haqiqiy Jakarta Bean Validation orqali tekshiradi.
 *
 * RegisterForm'ning guruhlar ketma-ketligi ham saqlangan: Format guruhi aynan
 * AuthController'da ishlatiladigan ValidationOrder.Sequence bilan tekshiriladi.
 * Telefon ixtiyoriyligi, boshida nol bo'lgan TOTP kodi va noto'g'ri formatlar
 * uchun regression testlar mavjud.
 */
class AuthInputValidationTest {

    @Test
    void registrationAcceptsOptionalAndFormattedPhone() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            RegisterForm form = registerForm();
            for (String phone : validPhones()) {
                form.setPhone(phone);
                assertTrue(validator.validate(form, ValidationOrder.Sequence.class).isEmpty(),
                        "Telefon uchun kutilmagan validatsiya xatosi");
            }
        }
    }

    @Test
    void registrationRejectsMalformedPhone() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            RegisterForm form = registerForm();
            for (String phone : invalidPhones()) {
                form.setPhone(phone);
                assertTrue(validator.validate(form, ValidationOrder.Sequence.class).stream()
                        .anyMatch(error -> error.getPropertyPath().toString().equals("phone")));
            }
        }
    }

    @Test
    void profileAcceptsOptionalAndFormattedPhone() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            ProfileForm form = profileForm();
            for (String phone : validPhones()) {
                form.setPhone(phone);
                assertTrue(validator.validate(form).isEmpty());
            }
        }
    }

    @Test
    void profileRejectsMalformedPhone() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            ProfileForm form = profileForm();
            for (String phone : invalidPhones()) {
                form.setPhone(phone);
                assertTrue(validator.validate(form).stream()
                        .anyMatch(error -> error.getPropertyPath().toString().equals("phone")));
            }
        }
    }

    @Test
    void serviceFormatRuleMatchesFormRule() {
        for (String phone : validPhones()) {
            assertTrue(PhoneNumberFormat.isValid(phone));
        }
        for (String phone : invalidPhones()) {
            assertFalse(PhoneNumberFormat.isValid(phone));
        }
    }

    @Test
    void totpAcceptsSixDigitsIncludingLeadingZero() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            TotpForm form = new TotpForm();
            form.setCode("012345");
            assertTrue(factory.getValidator().validate(form).isEmpty());
        }
    }

    @Test
    void totpRejectsMissingOrMalformedCode() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            TotpForm form = new TotpForm();
            for (String code : Arrays.asList(null, "", " ", "12345", "1234567", "12A456", "012 345", "٠١٢٣٤٥")) {
                form.setCode(code);
                assertFalse(validator.validate(form).isEmpty());
            }
        }
    }

    @Test
    void mfaSettingsValidatePasswordAndInheritedCode() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            MfaSettingsForm form = new MfaSettingsForm();
            form.setPassword("ExamplePassword123");
            form.setCode("012345");
            assertTrue(validator.validate(form).isEmpty());

            form.setCode("wrong");
            assertTrue(validator.validate(form).stream()
                    .anyMatch(error -> error.getPropertyPath().toString().equals("code")));

            form.setCode("012345");
            for (String password : Arrays.asList(null, "", " ", "x".repeat(73))) {
                form.setPassword(password);
                assertTrue(validator.validate(form).stream()
                        .anyMatch(error -> error.getPropertyPath().toString().equals("password")));
            }
        }
    }

    @Test
    void phoneErrorsUseSelectedLanguage() {
        try {
            ProfileForm form = profileForm();
            form.setPhone("bad");
            BeanPropertyBindingResult result = new BeanPropertyBindingResult(form, "form");
            result.rejectValue("phone", "Pattern");

            for (String locale : List.of("uz", "uz-Cyrl", "ru")) {
                LocaleContextHolder.setLocale(Locale.forLanguageTag(locale));
                String serviceMessage = AuthMessages.text("auth.error.phone.format");
                assertEquals(serviceMessage, new AuthMessages().fieldErrors(result, "phone"));

                String prefix = switch (locale) {
                    case "ru" -> "Неверный";
                    case "uz-Cyrl" -> "Телефон";
                    default -> "Telefon";
                };
                assertTrue(serviceMessage.startsWith(prefix));
            }
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
    }

    private RegisterForm registerForm() {
        RegisterForm form = new RegisterForm();
        form.setUsername("validation_user");
        form.setFullName("Test User");
        form.setEmail("user@example.test");
        form.setPassword("ExamplePassword123");
        return form;
    }

    private ProfileForm profileForm() {
        ProfileForm form = new ProfileForm();
        form.setFullName("Test User");
        form.setEmail("user@example.test");
        form.setLocale("uz");
        return form;
    }

    private List<String> validPhones() {
        return Arrays.asList(null, "", "  ", "+998901234567", "998901234567",
                "901234567", " +998 90 123 45 67 ", "90-123-45-67",
                "1234567", "+123456789012345");
    }

    private List<String> invalidPhones() {
        return List.of("abc", "+", "123456", "+01234567", "1234567890123456",
                "90abc1234567", "90++1234567", "+998--901234567",
                "998901234567-", "90  1234567", "١٢٣٤٥٦٧", " ".repeat(21));
    }
}
