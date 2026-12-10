package com.ananya.cyberfraud.fraud.rules;

import java.time.Duration;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class VelocityRule implements FraudRule {

    static final int MAX_IN_WINDOW = 5;
    static final Duration WINDOW = Duration.ofMinutes(10);

    public String code() { return "VELOCITY"; }

    public String description() {
        return "More than 5 transactions from the same customer within 10 minutes - typical of account takeover.";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        long recent = ctx.history().stream()
                .filter(t -> !t.getCreatedAt().isBefore(ctx.at().minus(WINDOW)))
                .count();
        if (recent + 1 > MAX_IN_WINDOW) {
            return Optional.of(new RuleHit(code(), 25, (recent + 1) + " transactions in the last 10 minutes"));
        }
        return Optional.empty();
    }
}
