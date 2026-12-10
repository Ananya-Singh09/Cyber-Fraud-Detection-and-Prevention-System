package com.ananya.cyberfraud.fraud.rules;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class BlocklistRule implements FraudRule {

    public String code() { return "BLOCKLIST"; }

    public String description() {
        return "Merchant, device or IP address is on the blocklist maintained by admins - always blocked.";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        if (!ctx.blocklisted().isEmpty()) {
            return Optional.of(new RuleHit(code(), 100, "On blocklist: " + String.join(", ", ctx.blocklisted())));
        }
        return Optional.empty();
    }
}
