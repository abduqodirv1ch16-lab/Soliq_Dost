package uz.pdp.soliqDost.domain.entity.ledger;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import uz.pdp.soliqDost.domain.entity.BaseEntity;

@Getter
@Setter
@Entity
@Table(name = "categories")
public class Category extends BaseEntity {
    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    private TransactionType type;

    @Column(name = "system_flag", nullable = false)
    private boolean systemFlag;

    @Column(name = "owner_user_id")
    private Long ownerUserId;
}
