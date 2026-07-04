package com.smartclaim.audit.service;

import com.smartclaim.audit.entity.AuditEvent;
import com.smartclaim.audit.repository.AuditEventRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuditEventService {

    private final AuditEventRepository auditEventRepository;

    public AuditEventService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional(readOnly = true)
    public List<AuditEvent> getTrailForClaim(UUID claimId) {
        return auditEventRepository.findByEntityTypeAndEntityIdOrderByCreatedAtAsc("CLAIM", claimId);
    }

    @Transactional(readOnly = true)
    public List<AuditEvent> search(String entityType, UUID actorId, Instant from, Instant to) {
        Specification<AuditEvent> spec = Specification
                .where(AuditEventSpecifications.hasEntityType(entityType))
                .and(AuditEventSpecifications.hasActor(actorId))
                .and(AuditEventSpecifications.createdAfter(from))
                .and(AuditEventSpecifications.createdBefore(to));
        return auditEventRepository.findAll(spec);
    }
}
