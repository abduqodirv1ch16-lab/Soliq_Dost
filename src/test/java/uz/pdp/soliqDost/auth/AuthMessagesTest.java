package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.StaticApplicationContext;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.expression.ThymeleafEvaluationContext;
import org.thymeleaf.templateresolver.StringTemplateResolver;
import org.springframework.validation.BeanPropertyBindingResult;
import uz.pdp.soliqDost.dto.auth.PrivacyRequestForm;
import uz.pdp.soliqDost.service.auth.AuthMessages;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/** Auth bundle'lari, Cyrillic script tanlash va forma xato matnlarini tekshiradi. */
class AuthMessagesTest {

    @AfterEach
    void resetLocale() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void supportedLocalesUseSeparateResources() {
        LocaleContextHolder.setLocale(Locale.forLanguageTag("uz"));
        assertEquals("Joriy parol", AuthMessages.text("auth.privacy.password"));
        LocaleContextHolder.setLocale(Locale.forLanguageTag("ru"));
        assertEquals("Текущий пароль", AuthMessages.text("auth.privacy.password"));
        LocaleContextHolder.setLocale(Locale.forLanguageTag("uz-Cyrl"));
        assertEquals("Жорий парол", AuthMessages.text("auth.privacy.password"));
    }

    @Test
    void fieldErrorsAreLocalizedWithoutShowingRejectedPassword() {
        LocaleContextHolder.setLocale(Locale.forLanguageTag("uz-Cyrl"));
        PrivacyRequestForm form = new PrivacyRequestForm();
        form.setCurrentPassword("secret-for-test");
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(form, "privacyForm");
        result.rejectValue("currentPassword", "password.invalid", "fallback");
        assertEquals("Жорий парол нотўғри", new AuthMessages().fieldErrors(result, "currentPassword"));
    }

    @Test
    void thymeleafRendersLocalizedErrorsWithoutPasswordValues() {
        try (StaticApplicationContext app = new StaticApplicationContext()) {
            app.getBeanFactory().registerSingleton("authMessages", new AuthMessages());
            app.refresh();
            Locale locale = Locale.forLanguageTag("uz-Cyrl");
            LocaleContextHolder.setLocale(locale);
            PrivacyRequestForm form = new PrivacyRequestForm();
            form.setCurrentPassword("test-secret-not-rendered");
            BeanPropertyBindingResult result = new BeanPropertyBindingResult(form, "privacyForm");
            result.rejectValue("currentPassword", "password.invalid", "fallback");

            Context context = new Context(locale);
            context.setVariable(ThymeleafEvaluationContext.THYMELEAF_EVALUATION_CONTEXT_CONTEXT_VARIABLE_NAME, new ThymeleafEvaluationContext(app, null));
            context.setVariable("org.springframework.validation.BindingResult.privacyForm", result);
            SpringTemplateEngine engine = new SpringTemplateEngine();
            engine.setTemplateResolver(new StringTemplateResolver());
            String html = engine.process("""
                    <p th:text="${@authMessages.message('auth.privacy.password')}"></p>
                    <p th:text="${@authMessages.fieldErrors(#ctx.getVariable('org.springframework.validation.BindingResult.privacyForm'), 'currentPassword')}"></p>
                    """, context);

            assertTrue(html.contains("Жорий парол нотўғри"));
            assertFalse(html.contains("test-secret-not-rendered"));
        }
    }
}
