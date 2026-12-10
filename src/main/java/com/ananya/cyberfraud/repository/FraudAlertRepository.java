package com.ananya.cyberfraud.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ananya.cyberfraud.entity.AlertStatus;
import com.ananya.cyberfraud.entity.FraudAlert;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {

    List<FraudAlert> findTop200ByStatusOrderByCreatedAtDesc(AlertStatus status);

    List<FraudAlert> findTop200ByOrderByCreatedAtDesc();

    long countByStatus(AlertStatus status);
}
