package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import uz.pdp.soliqDost.common.Role;
import uz.pdp.soliqDost.config.security.SecurityConfig;
import uz.pdp.soliqDost.controller.auth.TwoFactorController;
import uz.pdp.soliqDost.controller.auth.TwoFactorLoginController;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.repository.auth.UserRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.auth.AuthSessionAudit;
import uz.pdp.soliqDost.service.auth.AuthUser;
import uz.pdp.soliqDost.service.auth.AuthUserDetailsService;
import uz.pdp.soliqDost.service.auth.LoginSuccessHandler;
import uz.pdp.soliqDost.service.auth.TwoFactorServiceImpl;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;
import uz.pdp.soliqDost.service.auth.api.TwoFactorSettingsService;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Spring Security'ning haqiqiy filter chain'i va LoginSuccessHandler yordamida
 * autentifikatsiya vaqtida sessiya identifikatori almashishini tekshiradi.
 *
 * Oddiy login hamda TOTP'li login uchun avvaldan yaratilgan sessiyaning ID'si
 * saqlanib qolmasligi kerak. TOTP tasdiqlanmaguncha himoyalangan sahifa ochilmaydi.
 *
 * PostgreSQL va Authenticator ilovasi testga kerak emas: repository xotiradagi
 * ikkita test foydalanuvchisini qaytaradi, TOTP tekshiruvi deterministik stub.
 * TOTP algoritmining o'zi TwoFactorServiceTest'da alohida tekshiriladi.
 * Cookie bayroqlari va real Tomcat deploy sozlamalari bu testning doirasiga kirmaydi.
 */
class AuthSessionFixationTest {

    private static final String PASSWORD = "SessionTestPassword123";
    private static final String VALID_CODE = "012345";

    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private TestMfaSettingsService settings;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();

        settings = context.getBean(TestMfaSettingsService.class);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void passwordLoginChangesExistingSessionId() throws Exception {
        MockHttpSession before = newSession();
        String oldId = before.getId();

        MvcResult result = login(before, "normal_user");
        assertRedirect(result, "/");

        MockHttpSession after = sessionOf(result);
        assertNotEquals(oldId, after.getId(), "Login sessiya ID'sini yangilashi kerak");
        assertAuthenticated(after, 1L);

        MvcResult profile = mvc.perform(get("/profile").session(after)).andReturn();
        assertEquals(200, profile.getResponse().getStatus());
    }

    @Test
    void totpLoginChangesSessionAtBothStagesAndProtectsProfile() throws Exception {
        MockHttpSession before = newSession();
        String anonymousId = before.getId();

        MvcResult passwordStage = login(before, "mfa_user");
        assertRedirect(passwordStage, "/auth/2fa");
        MockHttpSession pending = sessionOf(passwordStage);
        String pendingId = pending.getId();
        assertNotEquals(anonymousId, pendingId);
        assertNotNull(pending.getAttribute(LoginSuccessHandler.PENDING_2FA));
        assertAnonymous(pending);

        MvcResult restricted = mvc.perform(get("/profile").session(pending)).andReturn();
        assertEquals(302, restricted.getResponse().getStatus());
        assertNotNull(restricted.getResponse().getRedirectedUrl());
        assertTrue(restricted.getResponse().getRedirectedUrl().endsWith("/auth/login"));

        MvcResult codeStage = mvc.perform(post("/auth/2fa").session(pending).with(csrf())
                .param("code", VALID_CODE)).andReturn();
        assertRedirect(codeStage, "/");

        MockHttpSession after = sessionOf(codeStage);
        assertNotEquals(pendingId, after.getId(), "TOTP tasdiqlanganda ID yana yangilanadi");
        assertNotEquals(anonymousId, after.getId());
        assertNull(after.getAttribute(LoginSuccessHandler.PENDING_2FA));
        assertAuthenticated(after, 2L);
        assertEquals(1, settings.verifyCalls);

        MvcResult profile = mvc.perform(get("/profile").session(after)).andReturn();
        assertEquals(200, profile.getResponse().getStatus());
    }

    @Test
    void malformedTotpCountsAttemptsWithoutCallingService() throws Exception {
        MvcResult passwordStage = login(newSession(), "mfa_user");
        assertRedirect(passwordStage, "/auth/2fa");
        MockHttpSession pending = sessionOf(passwordStage);

        // Format xatolari ham beshta urinish cheklovini chetlab o'tmasligi kerak.
        for (int i = 1; i <= 4; i++) {
            MvcResult result = mvc.perform(post("/auth/2fa").session(pending).with(csrf())
                    .param("code", "bad")).andReturn();
            assertRedirect(result, "/auth/2fa");
            assertEquals(Integer.valueOf(i), pending.getAttribute(LoginSuccessHandler.ATTEMPTS));
            assertAnonymous(pending);
        }

        // Kod maydoni umuman yuborilmasa ham @Valid ishlaydi.
        MvcResult fifth = mvc.perform(post("/auth/2fa").session(pending).with(csrf())).andReturn();
        assertRedirect(fifth, "/auth/login?error");
        assertTrue(pending.isInvalid());
        assertEquals(0, settings.verifyCalls);
    }

    @Test
    void malformedMfaSettingsAreRejectedBeforeService() throws Exception {
        MvcResult loggedIn = login(newSession(), "normal_user");
        assertRedirect(loggedIn, "/");
        MockHttpSession session = sessionOf(loggedIn);

        MvcResult result = mvc.perform(post("/profile/security/2fa/disable").session(session).with(csrf())
                .param("password", PASSWORD).param("code", "abc")).andReturn();
        assertRedirect(result, "/profile/security/2fa");
        assertEquals(0, settings.disableCalls);
        assertEquals(Integer.valueOf(1), session.getAttribute("mfaSettingsAttempts"));
        assertAuthenticated(session, 1L);
    }

    @Test
    void loginWithoutCsrfDoesNotAuthenticate() throws Exception {
        MockHttpSession before = newSession();
        String oldId = before.getId();

        MvcResult result = mvc.perform(post("/auth/login").session(before)
                .param("username", "normal_user").param("password", PASSWORD)).andReturn();

        assertEquals(403, result.getResponse().getStatus());
        assertEquals(oldId, before.getId());
        assertAnonymous(before);
    }

    private MockHttpSession newSession() {
        return new MockHttpSession(context.getServletContext());
    }

    private MvcResult login(MockHttpSession session, String username) throws Exception {
        return mvc.perform(post("/auth/login").session(session).with(csrf())
                .param("username", username).param("password", PASSWORD)).andReturn();
    }

    private MockHttpSession sessionOf(MvcResult result) {
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return session;
    }

    private void assertRedirect(MvcResult result, String destination) {
        assertEquals(302, result.getResponse().getStatus());
        assertEquals(destination, result.getResponse().getRedirectedUrl());
    }

    private void assertAnonymous(MockHttpSession session) {
        Object value = session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        if (value instanceof SecurityContext securityContext) {
            assertNull(securityContext.getAuthentication(), "2FA tugamasdan to'liq login bo'lmasligi kerak");
        } else {
            assertNull(value);
        }
    }

    private void assertAuthenticated(MockHttpSession session, Long expectedId) {
        Object value = session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        assertInstanceOf(SecurityContext.class, value);
        SecurityContext securityContext = (SecurityContext) value;
        assertNotNull(securityContext.getAuthentication());
        assertTrue(securityContext.getAuthentication().isAuthenticated());
        AuthUser user = assertInstanceOf(AuthUser.class, securityContext.getAuthentication().getPrincipal());
        assertEquals(expectedId, user.getId());
    }

    /** Faqat test uchun yaratiladigan minimal Spring MVC konteksti. */
    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SecurityConfig.class, TwoFactorLoginController.class, TwoFactorController.class, TestProfileController.class})
    static class TestConfig {

        @Bean
        UserRepository userRepository(PasswordEncoder encoder) {
            Map<String, User> users = Map.of(
                    "normal_user", testUser(1L, "normal_user", false, Role.USER, encoder),
                    "mfa_user", testUser(2L, "mfa_user", true, Role.ACCOUNTANT, encoder));

            return (UserRepository) Proxy.newProxyInstance(UserRepository.class.getClassLoader(),
                    new Class<?>[]{UserRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "findByUsername" -> Optional.ofNullable(users.get(args[0]));
                        case "toString" -> "TestUserRepository";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        @Bean
        AuthUserDetailsService userDetailsService(UserRepository repository) {
            return new AuthUserDetailsService(repository);
        }

        @Bean
        AuthSessionAudit authSessionAudit() {
            // Testning vazifasi session xavfsizligi; real audit DB chaqirilmaydi.
            AuditLogService fakeAudit = new AuditLogService(new JdbcTemplate()) {
                @Override
                public void log(Long actorId, String action, String entity, String entityId, String ip) {
                    // No-op: real PostgreSQL o'rniga izolyatsiyalangan test.
                }
            };
            return new AuthSessionAudit(fakeAudit);
        }

        @Bean
        LoginSuccessHandler loginSuccessHandler(AuthSessionAudit audit) {
            return new LoginSuccessHandler(audit);
        }

        @Bean
        CurrentUser currentUser() {
            return new CurrentUser();
        }

        @Bean
        TwoFactorService twoFactorService() {
            return new TwoFactorServiceImpl();
        }

        @Bean
        TestMfaSettingsService twoFactorSettingsService() {
            return new TestMfaSettingsService();
        }

        private User testUser(Long id, String username, boolean mfa, Role role, PasswordEncoder encoder) {
            User user = new User();
            ReflectionTestUtils.setField(user, "id", id);
            user.setUsername(username);
            user.setFullName("Session Test");
            user.setPasswordHash(encoder.encode(PASSWORD));
            user.setMfaEnabled(mfa);
            user.setRole(role);
            user.setLocale("uz");
            return user;
        }
    }

    /** Himoyalangan URL'ni tekshirish uchun real biznes logikasiz test endpoint. */
    @RestController
    static class TestProfileController {
        @GetMapping("/profile")
        public String profile() {
            return "Authenticated";
        }
    }

    /** Sessiya testini vaqtga bog'lamaslik uchun bitta ma'lum kodni qabul qiladi. */
    static class TestMfaSettingsService implements TwoFactorSettingsService {

        private int verifyCalls;
        private int disableCalls;

        @Override
        public boolean verifyLoginCode(Long userId, String code, String expectedPasswordHash) {
            verifyCalls++;
            return Objects.equals(userId, 2L) && VALID_CODE.equals(code) && expectedPasswordHash != null;
        }

        @Override
        public void enable(Long userId, String secret, String code, String currentPassword) {
            throw new UnsupportedOperationException("Not used in this test");
        }

        @Override
        public void disable(Long userId, String currentPassword, String code) {
            disableCalls++;
            throw new AssertionError("Invalid settings form reached service");
        }

        @Override
        public boolean isEnabled(Long userId) {
            return Objects.equals(userId, 2L);
        }

        @Override
        public boolean isRequired(Long userId) {
            return Objects.equals(userId, 2L);
        }
    }
}
