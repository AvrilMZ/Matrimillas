package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.audit.AuditAction;
import ar.uba.fi.ingsoft1.product_example.model.audit.AuditActorType;
import ar.uba.fi.ingsoft1.product_example.model.audit.AuditLogEntry;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.schemas.audit.AuditLogEntryDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.AuditLogEntryRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogEntryRepository auditLogEntryRepository;

    @Transactional
    public void recordGroupDissolved(Group group, Instant now) {
        auditLogEntryRepository.save(new AuditLogEntry(
                AuditAction.GROUP_DISSOLVED, AuditActorType.SYSTEM, group.getId(), group.getName(), true, now));
    }

    @Transactional(readOnly = true)
    public List<AuditLogEntryDTO> getAuditLog() {
        return auditLogEntryRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt", "id")).stream()
                .map(AuditLogEntryDTO::new)
                .toList();
    }
}
