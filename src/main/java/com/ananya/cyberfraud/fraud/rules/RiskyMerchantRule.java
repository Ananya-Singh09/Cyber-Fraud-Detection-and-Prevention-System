package com.ananya.cyberfraud.fraud.rules;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class RiskyMerchantRule implements FraudRule {

    public String code() { return "RISKY_MERCHANT"; }

    public String description() {
        return "Merchant category often used to cash out stolen money: gambling, crypto exchanges, gift cards.";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        if (ctx.category() != null && ctx.category().isHighRisk()) {
            return Optional.of(new RuleHit(code(), 15, "High-risk merchant category " + ctx.category()));
        }
        return Optional.empty();
    }
}
