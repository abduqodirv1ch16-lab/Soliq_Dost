package uz.pdp.soliqDost.calendar;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.domain.entity.calendar.TaxDeadline;
import uz.pdp.soliqDost.dto.calendar.DeadlineDto;
import uz.pdp.soliqDost.dto.calendar.DeadlineForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.reminder.Fakes;
import uz.pdp.soliqDost.repository.calendar.TaxDeadlineRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.security.BusinessAccessChecker;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.calendar.CalendarServiceImpl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Kalendar servisi: rejim filtri, biznes egaligi (IDOR) tekshiruvi va admin amalining audit jurnali. */
class CalendarServiceImplTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-17T05:00:00Z"), ZoneId.of("Asia/Tashkent"));

    private final List<String> repoCalls = new ArrayList<>();
    private final List<String> audit = new ArrayList<>();

    @BeforeEach
    void login() {
        Fakes.loginAs(5L);
    }

    @AfterEach
    void logout() {
        Fakes.clearUser();
    }

    @Test
    void withoutBusinessIdShowsAllDeadlinesAndSkipsAccessCheck() {
        // Ruxsat siyosati yo'q = tekshiruv chaqirilsa BusinessRuleException chiqadi; chiqmasa, chaqirilmagan.
        CalendarServiceImpl service = service(false, Optional.empty());
        List<DeadlineDto> list = service.upcoming(null);

        assertEquals(1, list.size());
        assertEquals(List.of("all-regimes 2027-01-17..2028-01-17"), repoCalls);
    }

    @Test
    void businessIdFiltersByRegime() {
        CalendarServiceImpl service = service(true, Optional.of("SODDALASHTIRILGAN"));
        service.upcoming(100L);

        assertEquals(List.of("regime=SODDALASHTIRILGAN 2027-01-17..2028-01-17"), repoCalls);
    }

    @Test
    void foreignBusinessIsRejected() {
        CalendarServiceImpl service = service(false, Optional.of("UMUMIY"));
        assertThrows(BusinessRuleException.class, () -> service.upcoming(999L));
        assertTrue(repoCalls.isEmpty()); // ma'lumotga umuman murojaat qilinmagan
    }

    @Test
    void createTrimsInputAndWritesAuditLog() {
        CalendarServiceImpl service = service(true, Optional.empty());
        DeadlineForm form = new DeadlineForm();
        form.setTitle("  QQS hisoboti ");
        form.setDueDate(LocalDate.of(2027, 1, 20));
        form.setRegime(" UMUMIY ");
        service.create(form, "127.0.0.1");

        assertEquals(List.of("save QQS hisoboti|UMUMIY"), repoCalls);
        assertEquals(List.of("5 DEADLINE_CREATE tax_deadlines 7 127.0.0.1"), audit);
    }

    private CalendarServiceImpl service(boolean accessAllowed, Optional<String> regime) {
        TaxDeadline existing = new TaxDeadline("QQS", LocalDate.of(2027, 1, 20), "UMUMIY");
        TaxDeadlineRepository repository = Fakes.proxy(TaxDeadlineRepository.class, Map.of(
                "findByDueDateBetweenOrderByDueDate", a -> {
                    repoCalls.add("all-regimes " + a[0] + ".." + a[1]);
                    return List.of(existing);
                },
                "findByRegimeAndDueDateBetweenOrderByDueDate", a -> {
                    repoCalls.add("regime=" + a[0] + " " + a[1] + ".." + a[2]);
                    return List.of(existing);
                },
                "save", a -> {
                    TaxDeadline d = (TaxDeadline) a[0];
                    repoCalls.add("save " + d.getTitle() + "|" + d.getRegime());
                    Fakes.set(d, "id", 7L);
                    return d;
                }));
        // Audit jurnali bazaga yozmasin: log() metodi bekor qilingan, chaqiruv faqat yig'iladi
        AuditLogService auditLog = new AuditLogService(null) {
            @Override
            public void log(Long actorId, String action, String entity, String entityId, String ip) {
                audit.add(actorId + " " + action + " " + entity + " " + entityId + " " + ip);
            }
        };
        return new CalendarServiceImpl(repository, id -> regime,
                new BusinessAccessChecker(List.of((userId, businessId) -> accessAllowed && businessId == 100L)),
                new CurrentUser(), auditLog, CLOCK);
    }
}
