package com.ananya.cyberfraud.fraud.rules;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.Rupees;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class NewDeviceRule implements FraudRule {

    static final BigDecimal HIGH_VALUE = new BigDecimal("20000");

    public String code() { return "NEW_DEVICE"; }

    public String description() {
        return "Payment from a device this customer has never used before (more points if the amount is over ₹20,000).";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        if (ctx.deviceSeenBefore() || ctx.history().isEmpty() || ctx.deviceId() == null) {
            return Optional.empty(); // a brand-new customer's first device isn't suspicious
        }
        if (ctx.amount().compareTo(HIGH_VALUE) > 0) {
            return Optional.of(new RuleHit(code(), 25, "New device " + ctx.deviceId() + " used for "
                    + Rupees.format(ctx.amount())));
        }
        return Optional.of(new RuleHit(code(), 15, "First payment from device " + ctx.deviceId()));
    }
}
