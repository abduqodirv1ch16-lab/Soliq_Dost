package uz.pdp.soliqDost.service.accountant;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import uz.pdp.soliqDost.dto.accountant.AccountantBusinessDto;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * C modulining query API'si tayyor bo'lguncha ishlatiladigan READ-ONLY adapter.
 *
 * V001__init.sql dagi barqaror id, owner_id, name ustunlarini parametrli SQL
 * bilan o'qiydi. businesses jadvaliga INSERT/UPDATE/DELETE qilmaydi.
 * FOR UPDATE faqat egalik tekshiruvi va parallel ruxsat o'zgarishlarini
 * bitta biznes bo'yicha ketma-ketlashtirish uchun yozuvni bloklaydi.
 *
 * C ning yangi API'si chiqqach, jamoa bilan kelishib shu adapterni almashtirish
 * kerak; qolgan M10 classlari va C modulining fayllari o'zgarmaydi.
 */
@Component
public class JdbcAccountantBusinessLookup implements AccountantBusinessLookup {

    private static final RowMapper<AccountantBusinessDto> ROW_MAPPER =
            (rs, rowNum) -> new AccountantBusinessDto(rs.getLong("id"), rs.getString("name"));

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    public JdbcAccountantBusinessLookup(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbcTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
    }

    @Override
    public List<AccountantBusinessDto> findOwnedBusinesses(Long ownerId) {
        return jdbcTemplate.query("SELECT id, name FROM businesses WHERE owner_id = ? ORDER BY name, id",
                ROW_MAPPER, ownerId);
    }

    @Override
    public List<AccountantBusinessDto> findBusinessesByIds(Collection<Long> businessIds) {
        if (businessIds.isEmpty()) return List.of();
        return namedJdbcTemplate.query("SELECT id, name FROM businesses WHERE id IN (:ids)",
                Map.of("ids", businessIds), ROW_MAPPER);
    }

    @Override
    public boolean lockOwnedBusiness(Long ownerId, Long businessId) {
        return !jdbcTemplate.queryForList(
                "SELECT id FROM businesses WHERE id = ? AND owner_id = ? FOR UPDATE",
                Long.class, businessId, ownerId).isEmpty();
    }
}
