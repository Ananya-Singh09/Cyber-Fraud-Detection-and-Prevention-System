package com.ananya.cyberfraud.fraud.rules;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class ForeignLocationRule implements FraudRule {

    public String code() { return "FOREIGN_LOCATION"; }

    public String description() {
        return "Payment made from a country other than the customer's home country.";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        String home = ctx.user().getHomeCountry();
        if (home != null && ctx.country() != null && !home.equalsIgnoreCase(ctx.country())) {
            return Optional.of(new RuleHit(code(), 20, "Payment from " + ctx.country() + ", customer's home is " + home));
        }
        return Optional.empty();
    }
}
