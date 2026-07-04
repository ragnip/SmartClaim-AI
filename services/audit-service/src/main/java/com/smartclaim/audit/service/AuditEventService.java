package com.smartclaim.audit.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartclaim.audit.entity.AuditEvent;
import com.smartclaim.audit.repository.AuditEventRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditEventService {

    private final AuditEventRepository auditEventRepository;
    private final ObjectMapper objectMapper;

    public AuditEventService(AuditEventRepository auditEventRepository, ObjectMapper objectMapper) {
        this.auditEventRepository = auditEventRepository;
        this.objectMapper = objectMapper;
    }

    /** Writes one immutable row per domain event consumed from Kafka. actorId may be null for system-triggered events. */
    @Transactional
    public void record(String entityType, UUID entityId, String eventType, UUID actorId, Object eventPayload) {
        Map<String, Object> payload = objectMapper.convertValue(eventPayload, new TypeReference<Map<String, Object>>() {
        });
        auditEventRepository.save(new AuditEvent(entityType, entityId, eventType, actorId, payload));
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
