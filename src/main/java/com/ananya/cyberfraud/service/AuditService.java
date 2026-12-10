package com.ananya.cyberfraud.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ananya.cyberfraud.dto.Dtos.AuditDto;
import com.ananya.cyberfraud.entity.AuditLog;
import com.ananya.cyberfraud.repository.AuditLogRepository;

@Service
public class AuditService {

    private final AuditLogRepository repo;

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    /** Own transaction, so the audit entry survives even if the caller's transaction rolls back (e.g. failed login). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String actor, String action, String details) {
        repo.save(new AuditLog(actor, action, details));
    }

    @Transactional(readOnly = true)
    public List<AuditDto> recent() {
        return repo.findTop200ByOrderByCreatedAtDesc().stream().map(AuditDto::of).toList();
    }
}
