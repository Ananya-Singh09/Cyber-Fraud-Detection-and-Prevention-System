package com.ananya.cyberfraud.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ananya.cyberfraud.dto.Dtos.PageDto;
import com.ananya.cyberfraud.dto.Dtos.RuleDto;
import com.ananya.cyberfraud.dto.Dtos.RulesResponse;
import com.ananya.cyberfraud.dto.Dtos.TransactionDto;
import com.ananya.cyberfraud.dto.Dtos.TransactionRequest;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Decision;
import com.ananya.cyberfraud.fraud.FraudEngine;
import com.ananya.cyberfraud.service.Cities;
import com.ananya.cyberfraud.service.TransactionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class TransactionController {

    private final TransactionService transactions;
    private final FraudEngine engine;

    public TransactionController(TransactionService transactions, FraudEngine engine) {
        this.transactions = transactions;
        this.engine = engine;
    }

    /** Make a payment: it's scored by the fraud engine in real time and approved, held or blocked. */
    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionDto create(@Valid @RequestBody TransactionRequest req, @AuthenticationPrincipal AppUser user) {
        return transactions.process(user, req);
    }

    @GetMapping("/transactions")
    public PageDto<TransactionDto> list(@AuthenticationPrincipal AppUser user,
                                        @RequestParam(required = false) Decision decision,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "25") int size) {
        return transactions.list(user, decision, page, size);
    }

    @GetMapping("/rules")
    public RulesResponse rules() {
        return new RulesResponse(engine.reviewThreshold(), engine.blockThreshold(),
                engine.rules().stream().map(r -> new RuleDto(r.code(), r.description())).toList());
    }

    @GetMapping("/cities")
    public List<String> cities() {
        return List.copyOf(Cities.KNOWN.keySet());
    }
}
