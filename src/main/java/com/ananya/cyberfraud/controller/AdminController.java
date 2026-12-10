package com.ananya.cyberfraud.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ananya.cyberfraud.dto.Dtos.AuditDto;
import com.ananya.cyberfraud.dto.Dtos.BlocklistDto;
import com.ananya.cyberfraud.dto.Dtos.BlocklistRequest;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Transaction;
import com.ananya.cyberfraud.service.AuditService;
import com.ananya.cyberfraud.service.BlocklistService;
import com.ananya.cyberfraud.service.SimulatorService;

import jakarta.validation.Valid;

/** Blocklist (read: analysts too), audit log and traffic simulator. Access is enforced in SecurityConfig. */
@RestController
@RequestMapping("/api")
public class AdminController {

    private final BlocklistService blocklist;
    private final AuditService audit;
    private final SimulatorService simulator;

    public AdminController(BlocklistService blocklist, AuditService audit, SimulatorService simulator) {
        this.blocklist = blocklist;
        this.audit = audit;
        this.simulator = simulator;
    }

    @GetMapping("/blocklist")
    public List<BlocklistDto> blocklist() {
        return blocklist.list();
    }

    @PostMapping("/blocklist")
    @ResponseStatus(HttpStatus.CREATED)
    public BlocklistDto add(@Valid @RequestBody BlocklistRequest req, @AuthenticationPrincipal AppUser admin) {
        return blocklist.add(req, admin);
    }

    @DeleteMapping("/blocklist/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable long id, @AuthenticationPrincipal AppUser admin) {
        blocklist.remove(id, admin);
    }

    @GetMapping("/audit")
    public List<AuditDto> audit() {
        return audit.recent();
    }

    @PostMapping("/simulate")
    public Map<String, Object> simulate(@RequestParam(defaultValue = "20") int count, @AuthenticationPrincipal AppUser admin) {
        List<Transaction> created = simulator.simulateNow(Math.min(Math.max(count, 1), 100));
        long flagged = created.stream().filter(t -> t.getDecision() != com.ananya.cyberfraud.entity.Decision.APPROVED).count();
        audit.log(admin.getEmail(), "SIMULATE", created.size() + " synthetic transactions, " + flagged + " flagged");
        return Map.of("created", created.size(), "flagged", flagged);
    }
}
