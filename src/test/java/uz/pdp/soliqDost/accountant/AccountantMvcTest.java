package uz.pdp.soliqDost.accountant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templatemode.TemplateMode;
import uz.pdp.soliqDost.config.security.SecurityConfig;
import uz.pdp.soliqDost.controller.accountant.AccountantAccessController;
import uz.pdp.soliqDost.controller.accountant.AccountantController;
import uz.pdp.soliqDost.dto.accountant.AccountantAccessDto;
import uz.pdp.soliqDost.dto.accountant.AccountantAccessPageDto;
import uz.pdp.soliqDost.dto.accountant.AccountantBusinessDto;
import uz.pdp.soliqDost.dto.accountant.AccountantClientDto;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.service.accountant.api.AccountantAccessService;
import uz.pdp.soliqDost.service.auth.AuthMessages;
import uz.pdp.soliqDost.service.auth.AuthSessionAudit;
import uz.pdp.soliqDost.service.auth.LoginSuccessHandler;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Haqiqiy SecurityConfig va Thymeleaf shablonlari bilan MVC tekshiruvi:
 * rollar, CSRF, forma validatsiyasi va HTML to'liq render bo'lishi.
 * DB amallari bu yerda stub; real biznes qoidalar service testida.
 */
class AccountantMvcTest {

    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private TestService service;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();
        service = context.getBean(TestService.class);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void tearDown() {
        if (context != null) context.close();
    }

    @Test
    void ownerPageActuallyRendersFormsAndCsrf() throws Exception {
        var response = mvc.perform(get("/accountant/access").with(user("owner").roles("USER")))
                .andReturn().getResponse();

        assertEquals(200, response.getStatus());
        String html = response.getContentAsString();
        assertTrue(html.contains("name=\"businessId\""));
        assertTrue(html.contains("name=\"accountantUsername\""));
        assertTrue(html.contains("/accountant/access/1/revoke"));
        assertTrue(html.contains("name=\"_csrf\""));
        assertTrue(html.contains("&lt;script&gt;"));
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("</html>"));
    }

    @Test
    void accountantPageActuallyRendersClientAndLedgerLink() throws Exception {
        var response = mvc.perform(get("/accountant/clients").with(user("accountant").roles("ACCOUNTANT")))
                .andReturn().getResponse();

        assertEquals(200, response.getStatus());
        assertTrue(response.getContentAsString().contains("/ledger?businessId=10"));
        assertTrue(response.getContentAsString().contains("</html>"));
    }

    @Test
    void userAndAccountantCannotOpenEachOthersPages() throws Exception {
        assertEquals(403, mvc.perform(get("/accountant/access").with(user("accountant").roles("ACCOUNTANT")))
                .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(get("/accountant/clients").with(user("owner").roles("USER")))
                .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(get("/accountant/clients").with(user("admin").roles("ADMIN")))
                .andReturn().getResponse().getStatus());
    }

    @Test
    void anonymousRequestRedirectsToLogin() throws Exception {
        var response = mvc.perform(get("/accountant/clients")).andReturn().getResponse();
        assertEquals(302, response.getStatus());
        assertTrue(response.getRedirectedUrl().endsWith("/auth/login"));
    }

    @Test
    void grantAndRevokeRequireCsrfAndOwnerRole() throws Exception {
        assertEquals(403, mvc.perform(post("/accountant/access/grant").with(user("owner").roles("USER"))
                .param("businessId", "10").param("accountantUsername", "accountant"))
                .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(post("/accountant/access/1/revoke").with(user("owner").roles("USER")))
                .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(post("/accountant/access/grant").with(user("accountant").roles("ACCOUNTANT"))
                .with(csrf()).param("businessId", "10").param("accountantUsername", "someone"))
                .andReturn().getResponse().getStatus());
        assertEquals(0, service.grantCalls);
        assertEquals(0, service.revokeCalls);
    }

    @Test
    void malformedGrantRendersErrorAndDoesNotCallGrant() throws Exception {
        var response = mvc.perform(post("/accountant/access/grant").with(user("owner").roles("USER"))
                .with(csrf()).param("businessId", "-1").param("accountantUsername", " "))
                .andReturn().getResponse();

        assertEquals(200, response.getStatus());
        assertEquals(0, service.grantCalls);
        assertTrue(response.getContentAsString().contains("field-error"));
        assertTrue(response.getContentAsString().contains("</html>"));
    }

    @Test
    void validGrantAndRevokeFollowPostRedirectGet() throws Exception {
        var grant = mvc.perform(post("/accountant/access/grant").with(user("owner").roles("USER"))
                .with(csrf()).param("businessId", "10").param("accountantUsername", "accountant"))
                .andReturn().getResponse();
        assertEquals(302, grant.getStatus());
        assertEquals("/accountant/access", grant.getRedirectedUrl());

        var revoke = mvc.perform(post("/accountant/access/1/revoke").with(user("owner").roles("USER")).with(csrf()))
                .andReturn().getResponse();
        assertEquals(302, revoke.getStatus());
        assertEquals("/accountant/access", revoke.getRedirectedUrl());
        assertEquals(1, service.grantCalls);
        assertEquals(1, service.revokeCalls);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SecurityConfig.class, AccountantAccessController.class, AccountantController.class})
    static class TestConfig {
        @Bean
        TestService accountantAccessService() {
            return new TestService();
        }

        @Bean
        AuthMessages authMessages() {
            return new AuthMessages();
        }

        @Bean
        UserDetailsService userDetailsService() {
            return username -> { throw new UsernameNotFoundException("Test account"); };
        }

        @Bean
        LoginSuccessHandler loginSuccessHandler() {
            return new LoginSuccessHandler(new AuthSessionAudit(new AuditLogService(null)));
        }

        @Bean
        SpringTemplateEngine templateEngine(ApplicationContext applicationContext) {
            SpringResourceTemplateResolver resolver = new SpringResourceTemplateResolver();
            resolver.setApplicationContext(applicationContext);
            resolver.setPrefix("classpath:/templates/");
            resolver.setSuffix(".html");
            resolver.setTemplateMode(TemplateMode.HTML);
            resolver.setCharacterEncoding("UTF-8");
            resolver.setCacheable(false);

            SpringTemplateEngine engine = new SpringTemplateEngine();
            engine.setTemplateResolver(resolver);
            return engine;
        }

        @Bean
        ThymeleafViewResolver viewResolver(SpringTemplateEngine engine) {
            ThymeleafViewResolver resolver = new ThymeleafViewResolver();
            resolver.setTemplateEngine(engine);
            resolver.setCharacterEncoding("UTF-8");
            resolver.setContentType("text/html;charset=UTF-8");
            resolver.setOrder(1);
            return resolver;
        }
    }

    static class TestService implements AccountantAccessService {
        int grantCalls;
        int revokeCalls;

        @Override
        public AccountantAccessPageDto getAccessPage(String ip) {
            return new AccountantAccessPageDto(List.of(new AccountantBusinessDto(10L, "<script>test</script>")),
                    List.of(new AccountantAccessDto(1L, 10L, "Test biznes", "accountant", Instant.EPOCH)));
        }

        @Override
        public void grant(Long businessId, String accountantUsername, String ip) {
            grantCalls++;
        }

        @Override
        public boolean revoke(Long accessId, String ip) {
            revokeCalls++;
            return true;
        }

        @Override
        public List<AccountantClientDto> getClients(String ip) {
            return List.of(new AccountantClientDto(10L, "Test biznes", Instant.EPOCH));
        }
    }
}
