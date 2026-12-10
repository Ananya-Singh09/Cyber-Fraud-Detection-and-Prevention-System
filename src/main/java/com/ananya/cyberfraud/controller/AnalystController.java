package com.ananya.cyberfraud.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ananya.cyberfraud.dto.Dtos.AlertDto;
import com.ananya.cyberfraud.dto.Dtos.DashboardDto;
import com.ananya.cyberfraud.dto.Dtos.ResolveRequest;
import com.ananya.cyberfraud.entity.AlertStatus;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.service.AlertService;
import com.ananya.cyberfraud.service.DashboardService;

import jakarta.validation.Valid;

/** Endpoints for fraud analysts (and admins). Access is enforced in SecurityConfig. */
@RestController
@RequestMapping("/api")
public class AnalystController {

    private final AlertService alerts;
    private final DashboardService dashboard;

    public AnalystController(AlertService alerts, DashboardService dashboard) {
        this.alerts = alerts;
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard/summary")
    public DashboardDto summary(@RequestParam(defaultValue = "14") int days) {
        return dashboard.summary(Math.min(Math.max(days, 1), 60));
    }

    @GetMapping("/alerts")
    public List<AlertDto> alerts(@RequestParam(required = false) AlertStatus status) {
        return alerts.list(status);
    }

    @PostMapping("/alerts/{id}/resolve")
    public AlertDto resolve(@PathVariable long id, @Valid @RequestBody ResolveRequest req,
                            @AuthenticationPrincipal AppUser analyst) {
        return alerts.resolve(id, req, analyst);
    }
}
