package com.ananya.cyberfraud.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Decision;
import com.ananya.cyberfraud.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /** History the fraud engine looks at: this user's transactions in a window before a point in time. */
    List<Transaction> findByUserAndCreatedAtBetweenOrderByCreatedAtDesc(AppUser user, Instant from, Instant to);

    boolean existsByUserAndDeviceIdAndCreatedAtBefore(AppUser user, String deviceId, Instant before);

    Page<Transaction> findByUserOrderByCreatedAtDesc(AppUser user, Pageable pageable);

    Page<Transaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<Transaction> findByDecisionOrderByCreatedAtDesc(Decision decision, Pageable pageable);

    List<Transaction> findByCreatedAtAfter(Instant since);

    @Query("select h.code, count(*) from Transaction t join t.ruleHits h where t.createdAt >= :since "
            + "group by h.code order by count(*) desc")
    List<Object[]> topRules(@Param("since") Instant since);
}
