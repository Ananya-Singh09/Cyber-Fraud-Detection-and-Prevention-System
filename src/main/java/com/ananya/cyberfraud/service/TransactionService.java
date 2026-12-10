package com.ananya.cyberfraud.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ananya.cyberfraud.dto.Dtos.PageDto;
import com.ananya.cyberfraud.dto.Dtos.TransactionDto;
import com.ananya.cyberfraud.dto.Dtos.TransactionRequest;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.BlocklistEntry;
import com.ananya.cyberfraud.entity.Decision;
import com.ananya.cyberfraud.entity.FraudAlert;
import com.ananya.cyberfraud.entity.Role;
import com.ananya.cyberfraud.entity.Transaction;
import com.ananya.cyberfraud.fraud.FraudEngine;
import com.ananya.cyberfraud.fraud.Rupees;
import com.ananya.cyberfraud.fraud.TransactionContext;
import com.ananya.cyberfraud.repository.BlocklistRepository;
import com.ananya.cyberfraud.repository.FraudAlertRepository;
import com.ananya.cyberfraud.repository.TransactionRepository;

/** Scores a payment in real time, stores it, and raises an alert when it's held or blocked. */
@Service
public class TransactionService {

    static final Duration HISTORY_WINDOW = Duration.ofDays(30);

    private final TransactionRepository transactions;
    private final FraudAlertRepository alerts;
    private final BlocklistRepository blocklist;
    private final FraudEngine engine;
    private final AuditService audit;

    public TransactionService(TransactionRepository transactions, FraudAlertRepository alerts,
                              BlocklistRepository blocklist, FraudEngine engine, AuditService audit) {
        this.transactions = transactions;
        this.alerts = alerts;
        this.blocklist = blocklist;
        this.engine = engine;
        this.audit = audit;
    }

    @Transactional
    public TransactionDto process(AppUser user, TransactionRequest req) {
        return TransactionDto.of(process(user, req, Instant.now(), true));
    }

    /** {@code at} lets the demo seeder replay history in the past; real requests use now. */
    @Transactional
    public Transaction process(AppUser user, TransactionRequest req, Instant at, boolean audited) {
        List<Transaction> history = transactions.findByUserAndCreatedAtBetweenOrderByCreatedAtDesc(
                user, at.minus(HISTORY_WINDOW), at);
        boolean deviceSeen = transactions.existsByUserAndDeviceIdAndCreatedAtBefore(user, req.deviceId(), at);

        List<String> listed = new ArrayList<>();
        if (blocklist.existsByTypeAndEntryValueIgnoreCase(BlocklistEntry.Type.MERCHANT, req.merchant())) {
            listed.add("merchant " + req.merchant());
        }
        if (blocklist.existsByTypeAndEntryValueIgnoreCase(BlocklistEntry.Type.DEVICE, req.deviceId())) {
            listed.add("device " + req.deviceId());
        }
        if (req.ipAddress() != null && blocklist.existsByTypeAndEntryValueIgnoreCase(BlocklistEntry.Type.IP, req.ipAddress())) {
            listed.add("IP " + req.ipAddress());
        }

        Double lat = req.latitude();
        Double lon = req.longitude();
        if (lat == null || lon == null) {
            double[] c = Cities.coords(req.city());
            if (c != null) {
                lat = c[0];
                lon = c[1];
            }
        }

        TransactionContext ctx = new TransactionContext(user, req.amount(), req.merchant(), req.merchantCategory(),
                req.channel(), req.deviceId(), req.ipAddress(), req.country().toUpperCase(), req.city(), lat, lon, at,
                history, deviceSeen, listed);
        FraudEngine.Assessment result = engine.assess(ctx);

        Transaction txn = new Transaction(user, req.amount(), req.merchant(), req.merchantCategory(), req.channel(),
                req.deviceId(), req.ipAddress(), req.country().toUpperCase(), req.city(), lat, lon, at);
        txn.applyAssessment(result.score(), result.decision(), result.hits());
        txn = transactions.save(txn);

        if (result.decision() != Decision.APPROVED) {
            alerts.save(new FraudAlert(txn, FraudEngine.severityFor(result.score()), at));
        }
        if (audited) {
            audit.log(user.getEmail(), "TRANSACTION_" + result.decision(),
                    "#" + txn.getId() + " " + Rupees.format(req.amount()) + " at " + req.merchant() + ", score " + result.score());
        }
        return txn;
    }

    @Transactional(readOnly = true)
    public PageDto<TransactionDto> list(AppUser viewer, Decision decision, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Transaction> result;
        if (viewer.getRole() == Role.CUSTOMER) {
            result = transactions.findByUserOrderByCreatedAtDesc(viewer, pr); // customers only see their own
        } else if (decision != null) {
            result = transactions.findByDecisionOrderByCreatedAtDesc(decision, pr);
        } else {
            result = transactions.findAllByOrderByCreatedAtDesc(pr);
        }
        return new PageDto<>(result.map(TransactionDto::of).getContent(), pr.getPageNumber(), pr.getPageSize(),
                result.getTotalElements());
    }
}
