package com.ananya.cyberfraud.fraud.rules;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class CardTestingRule implements FraudRule {

    static final BigDecimal SMALL = new BigDecimal("100");
    static final Duration WINDOW = Duration.ofMinutes(15);

    public String code() { return "CARD_TESTING"; }

    public String description() {
        return "Three or more tiny payments (under ₹100) within 15 minutes - fraudsters test stolen cards "
                + "with small amounts before a big purchase.";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        long small = ctx.history().stream()
                .filter(t -> !t.getCreatedAt().isBefore(ctx.at().minus(WINDOW)))
                .filter(t -> t.getAmount().compareTo(SMALL) < 0)
                .count();
        boolean currentSmall = ctx.amount().compareTo(SMALL) < 0;
        long total = small + (currentSmall ? 1 : 0);
        if (total >= 3) {
            return Optional.of(new RuleHit(code(), 35, total + " payments under ₹100 within 15 minutes"));
        }
        return Optional.empty();
    }
}
