package uz.pdp.soliqDost.service.calendar;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.calendar.TaxDeadline;
import uz.pdp.soliqDost.dto.calendar.DeadlineDto;
import uz.pdp.soliqDost.dto.calendar.DeadlineForm;
import uz.pdp.soliqDost.dto.calendar.MonthDto;
import uz.pdp.soliqDost.repository.calendar.TaxDeadlineRepository;
import uz.pdp.soliqDost.security.AuditLogService;
import uz.pdp.soliqDost.security.BusinessAccessChecker;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.calendar.api.CalendarService;
import uz.pdp.soliqDost.service.calendar.api.RegimeLookup;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/**
 * Kalendar mantig'i. Controller faqat shu servisni chaqiradi (repository'ga to'g'ridan-to'g'ri emas).
 *
 * <p>businessId bilan chaqirilganda tartib: (1) BusinessAccessChecker foydalanuvchi bu biznesga egami deb tekshiradi
 * (boshqa odamning biznesini ko'rishdan himoya, IDOR); (2) RegimeLookup biznes rejimini aytadi; (3) faqat shu
 * rejimdagi muddatlar qaytadi. businessId bo'lmasa, barcha muddatlar ko'rsatiladi.
 *
 * <p>Sinf darajasidagi readOnly tranzaksiya o'qish metodlari uchun; yozuvchi create() o'zining @Transactional i bilan.
 */
@Service
@Transactional(readOnly = true)
public class CalendarServiceImpl implements CalendarService {

    private static final ZoneId TASHKENT = ZoneId.of("Asia/Tashkent");

    private final TaxDeadlineRepository repository;
    private final RegimeLookup regimeLookup;
    private final BusinessAccessChecker accessChecker;
    private final CurrentUser currentUser;
    private final AuditLogService auditLogService;
    private final Clock clock;

    @Autowired
    public CalendarServiceImpl(TaxDeadlineRepository repository, RegimeLookup regimeLookup,
                               BusinessAccessChecker accessChecker, CurrentUser currentUser,
                               AuditLogService auditLogService) {
        this(repository, regimeLookup, accessChecker, currentUser, auditLogService, Clock.system(TASHKENT));
    }

    // NEGA ikkita konstruktor: ilovada Clock bean yo'q (Spring @Autowired belgili birinchisini ishlatadi),
    // testda esa ikkinchisi orqali qat'iy vaqt beriladi. Hamma "bugun" hisobi Asia/Tashkent zonasida.
    public CalendarServiceImpl(TaxDeadlineRepository repository, RegimeLookup regimeLookup,
                        BusinessAccessChecker accessChecker, CurrentUser currentUser,
                        AuditLogService auditLogService, Clock clock) {
        this.repository = repository;
        this.regimeLookup = regimeLookup;
        this.accessChecker = accessChecker;
        this.currentUser = currentUser;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    @Override
    public List<DeadlineDto> upcoming(Long businessId) {
        LocalDate today = LocalDate.now(clock);
        return find(businessId, today, today.plusYears(1));
    }

    @Override
    public MonthDto month(Long businessId, YearMonth month) {
        YearMonth ym = month != null ? month : YearMonth.now(clock);
        return MonthGrid.build(ym, find(businessId, ym.atDay(1), ym.atEndOfMonth()));
    }

    @Override
    public List<DeadlineDto> dueOn(LocalDate date) {
        return repository.findByDueDate(date).stream().map(this::toDto).toList();
    }

    @Override
    public List<DeadlineDto> all() {
        return repository.findAllByOrderByDueDateDesc().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public void create(DeadlineForm form, String ip) {
        TaxDeadline saved = repository.save(
                new TaxDeadline(form.getTitle().trim(), form.getDueDate(), form.getRegime().trim()));
        auditLogService.log(currentUser.requireId(), "DEADLINE_CREATE", "tax_deadlines",
                String.valueOf(saved.getId()), ip);
    }

    private List<DeadlineDto> find(Long businessId, LocalDate from, LocalDate to) {
        Optional<String> regime = Optional.empty();
        if (businessId != null) {
            // DIQQAT: bu tekshiruvni olib tashlamang. Usiz foydalanuvchi URL dagi businessId ni almashtirib,
            // boshqa tadbirkorning ma'lumotiga kira oladi.
            accessChecker.checkAccess(currentUser.requireId(), businessId);
            regime = regimeLookup.regimeOf(businessId);
        }
        List<TaxDeadline> list = regime.isPresent()
                ? repository.findByRegimeAndDueDateBetweenOrderByDueDate(regime.get(), from, to)
                : repository.findByDueDateBetweenOrderByDueDate(from, to);
        return list.stream().map(this::toDto).toList();
    }

    private DeadlineDto toDto(TaxDeadline d) {
        return new DeadlineDto(d.getId(), d.getTitle(), d.getDueDate(), d.getRegime());
    }
}
