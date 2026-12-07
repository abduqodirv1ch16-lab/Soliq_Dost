package uz.pdp.soliqDost.security;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
@Service
public class AuditLogService {
    private final JdbcTemplate jdbcTemplate;
    public AuditLogService(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }
    public void log(Long actorId, String action, String entity, String entityId, String ip) {
        jdbcTemplate.update("INSERT INTO audit_logs(actor_id, action, entity, entity_id, ip) VALUES (?, ?, ?, ?, ?)", actorId, action, entity, entityId, ip);
    }
}
