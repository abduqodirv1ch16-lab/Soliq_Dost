package uz.pdp.soliqDost.domain.entity.business;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import uz.pdp.soliqDost.domain.entity.BaseEntity;
import uz.pdp.soliqDost.domain.entity.auth.User;

import java.math.BigDecimal;

@Entity
@Table(name = "businesses")
@Getter
@Setter
@NoArgsConstructor
public class Business extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "stir", length = 32)
    private String stir;

    @Column(name = "activity_type", length = 120)
    private String activityType;

    @Column(name = "region", length = 100)
    private String region;

    @Column(name = "employee_count")
    private Integer employeeCount;

    @Column(name = "annual_turnover", precision = 18, scale = 2)
    private BigDecimal annualTurnover;

    @Column(name = "tax_regime", length = 40)
    private String taxRegime;

}