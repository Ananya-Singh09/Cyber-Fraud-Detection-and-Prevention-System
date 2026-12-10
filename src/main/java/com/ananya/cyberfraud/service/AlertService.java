package com.ananya.cyberfraud.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ananya.cyberfraud.dto.Dtos.AlertDto;
import com.ananya.cyberfraud.dto.Dtos.ResolveRequest;
import com.ananya.cyberfraud.entity.AlertStatus;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.BlocklistEntry;
import com.ananya.cyberfraud.entity.FraudAlert;
import com.ananya.cyberfraud.exception.ApiException;
import com.ananya.cyberfraud.repository.BlocklistRepository;
import com.ananya.cyberfraud.repository.FraudAlertRepository;

@Service
public class AlertService {

    private final FraudAlertRepository alerts;
    private final BlocklistRepository blocklist;
    private final AuditService audit;

    public AlertService(FraudAlertRepository alerts, BlocklistRepository blocklist, AuditService audit) {
        this.alerts = alerts;
        this.blocklist = blocklist;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<AlertDto> list(AlertStatus status) {
        List<FraudAlert> found = status == null ? alerts.findTop200ByOrderByCreatedAtDesc()
                : alerts.findTop200ByStatusOrderByCreatedAtDesc(status);
        return found.stream().map(AlertDto::of).toList();
    }

    /**
     * An analyst closes an alert. Confirming fraud also blocklists the device used, so the
     * same fraudster is stopped automatically next time - the system learns from decisions.
     */
    @Transactional
    public AlertDto resolve(long id, ResolveRequest req, AppUser analyst) {
        FraudAlert alert = alerts.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Alert not found."));
        if (alert.getStatus() != AlertStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "This alert is already resolved.");
        }
        if (req.status() == AlertStatus.OPEN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose CONFIRMED_FRAUD or FALSE_POSITIVE.");
        }
        alert.resolve(req.status(), analyst.getEmail(), req.note());

        String device = alert.getTransaction().getDeviceId();
        if (req.status() == AlertStatus.CONFIRMED_FRAUD && device != null
                && !blocklist.existsByTypeAndEntryValueIgnoreCase(BlocklistEntry.Type.DEVICE, device)) {
            blocklist.save(new BlocklistEntry(BlocklistEntry.Type.DEVICE, device,
                    "Confirmed fraud on alert #" + id, analyst.getEmail()));
        }
        audit.log(analyst.getEmail(), "ALERT_" + req.status(), "Alert #" + id + " (transaction #"
                + alert.getTransaction().getId() + ")" + (req.note() == null || req.note().isBlank() ? "" : ": " + req.note()));
        return AlertDto.of(alert);
    }
}
