package com.ananya.cyberfraud.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ananya.cyberfraud.dto.Dtos.DailyPoint;
import com.ananya.cyberfraud.dto.Dtos.DashboardDto;
import com.ananya.cyberfraud.dto.Dtos.TransactionDto;
import com.ananya.cyberfraud.entity.AlertStatus;
import com.ananya.cyberfraud.entity.Decision;
import com.ananya.cyberfraud.entity.Transaction;
import com.ananya.cyberfraud.repository.FraudAlertRepository;
import com.ananya.cyberfraud.repository.TransactionRepository;

@Service
public class DashboardService {

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final TransactionRepository transactions;
    private final FraudAlertRepository alerts;

    public DashboardService(TransactionRepository transactions, FraudAlertRepository alerts) {
        this.transactions = transactions;
        this.alerts = alerts;
    }

    @Transactional(readOnly = true)
    public DashboardDto summary(int days) {
        Instant since = Instant.now().minus(Duration.ofDays(days));
        List<Transaction> txns = transactions.findByCreatedAtAfter(since);

        long approved = 0, review = 0, blocked = 0;
        BigDecimal total = BigDecimal.ZERO, blockedAmount = BigDecimal.ZERO;
        Map<LocalDate, long[]> perDay = new LinkedHashMap<>();
        LocalDate today = LocalDate.now(IST);
        for (int i = days - 1; i >= 0; i--) {
            perDay.put(today.minusDays(i), new long[3]);
        }

        for (Transaction t : txns) {
            total = total.add(t.getAmount());
            int idx = t.getDecision() == Decision.APPROVED ? 0 : t.getDecision() == Decision.REVIEW ? 1 : 2;
            if (idx == 0) approved++;
            else if (idx == 1) review++;
            else {
                blocked++;
                blockedAmount = blockedAmount.add(t.getAmount());
            }
            long[] bucket = perDay.get(t.getCreatedAt().atZone(IST).toLocalDate());
            if (bucket != null) {
                bucket[idx]++;
            }
        }

        List<DailyPoint> daily = new ArrayList<>();
        perDay.forEach((d, c) -> daily.add(new DailyPoint(d.toString(), c[0], c[1], c[2])));

        List<Map<String, Object>> topRules = new ArrayList<>();
        for (Object[] row : transactions.topRules(since)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", row[0]);
            m.put("count", row[1]);
            topRules.add(m);
        }

        List<TransactionDto> flagged = txns.stream()
                .filter(t -> t.getDecision() != Decision.APPROVED)
                .sorted(Comparator.comparing(Transaction::getCreatedAt).reversed())
                .limit(8)
                .map(TransactionDto::of)
                .toList();

        double blockRate = txns.isEmpty() ? 0 : Math.round(1000.0 * blocked / txns.size()) / 10.0;
        return new DashboardDto(txns.size(), approved, review, blocked, alerts.countByStatus(AlertStatus.OPEN),
                blockedAmount.setScale(2, RoundingMode.HALF_UP), total.setScale(2, RoundingMode.HALF_UP), blockRate,
                daily, topRules, flagged);
    }
}
