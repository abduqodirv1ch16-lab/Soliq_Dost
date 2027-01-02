package uz.pdp.soliqDost.accountant;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.validation.BeanPropertyBindingResult;
import uz.pdp.soliqDost.dto.accountant.GrantAccessForm;
import uz.pdp.soliqDost.service.auth.AuthMessages;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Grant formasining haqiqiy Jakarta Bean Validation va uch til
 * resurslari bilan ishlashini tekshiradi.
 */
class GrantAccessFormValidationTest {

    @Test
    void validAndInvalidForms() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            GrantAccessForm form = new GrantAccessForm();
            assertEquals(2, validator.validate(form).size());

            form.setBusinessId(-1L);
            form.setAccountantUsername(" ");
            assertEquals(2, validator.validate(form).size());

            form.setBusinessId(1L);
            form.setAccountantUsername("x".repeat(101));
            assertEquals(1, validator.validate(form).size());

            form.setAccountantUsername("accountant");
            assertTrue(validator.validate(form).isEmpty());
        }
    }

    @Test
    void validationErrorsAreTranslatedInAllSupportedLocales() {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new GrantAccessForm(), "grantForm");
        result.rejectValue("businessId", "NotNull", "fallback");
        try {
            LocaleContextHolder.setLocale(Locale.forLanguageTag("uz"));
            assertEquals("Biznesni tanlang.", new AuthMessages().fieldErrors(result, "businessId"));
            LocaleContextHolder.setLocale(Locale.forLanguageTag("ru"));
            assertEquals("Выберите бизнес.", new AuthMessages().fieldErrors(result, "businessId"));
            LocaleContextHolder.setLocale(Locale.forLanguageTag("uz-Cyrl"));
            assertEquals("Бизнесни танланг.", new AuthMessages().fieldErrors(result, "businessId"));
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
    }
}
