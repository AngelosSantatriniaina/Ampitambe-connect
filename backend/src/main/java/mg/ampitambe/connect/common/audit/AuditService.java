package mg.ampitambe.connect.common.audit;

import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public void log(UUID actorId, String action, String entityType, Object entityId, Map<String, Object> details, String ip) {
        repository.save(new AuditLog(actorId, action, entityType, entityId == null ? null : entityId.toString(), details, ip));
    }
}
