package uz.pdp.soliqDost.domain.entity.calendar;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import uz.pdp.soliqDost.domain.entity.BaseEntity;

import java.time.LocalDate;

/**
 * Soliq muddati (jadval: tax_deadlines), masalan "QQS hisoboti, 20.01.2027, UMUMIY rejim".
 * Muddat sanalari kodga yozilmaydi: admin rasmiy manbadan /admin/deadlines orqali kiritadi (TZ 6-bo'lim).
 * rule_id kelajakda C ning tax_rules jadvaliga bog'lanadi; hozircha bo'sh.
 * created_at / updated_at BaseEntity dan keladi.
 */
@Entity
@Table(name = "tax_deadlines")
public class TaxDeadline extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, length = 40)
    private String regime;

    @Column(name = "rule_id")
    private Long ruleId;

    protected TaxDeadline() {
    }

    public TaxDeadline(String title, LocalDate dueDate, String regime) {
        this.title = title;
        this.dueDate = dueDate;
        this.regime = regime;
    }

    public String getTitle() { return title; }
    public LocalDate getDueDate() { return dueDate; }
    public String getRegime() { return regime; }
    public Long getRuleId() { return ruleId; }
}
