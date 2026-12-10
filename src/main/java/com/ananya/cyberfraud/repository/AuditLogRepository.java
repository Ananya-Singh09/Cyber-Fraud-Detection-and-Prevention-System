package com.ananya.cyberfraud.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ananya.cyberfraud.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop200ByOrderByCreatedAtDesc();
}
