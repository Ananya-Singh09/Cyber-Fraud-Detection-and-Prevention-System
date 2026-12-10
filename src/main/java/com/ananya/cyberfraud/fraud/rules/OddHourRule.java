package com.ananya.cyberfraud.fraud.rules;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.Rupees;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class OddHourRule implements FraudRule {

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    static final BigDecimal MIN_AMOUNT = new BigDecimal("10000");

    public String code() { return "ODD_HOUR"; }

    public String description() {
        return "Payment over ₹10,000 between midnight and 5 am IST, when genuine large purchases are rare.";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        int hour = ctx.at().atZone(IST).getHour();
        if (hour < 5 && ctx.amount().compareTo(MIN_AMOUNT) > 0) {
            return Optional.of(new RuleHit(code(), 10,
                    Rupees.format(ctx.amount()) + " at " + String.format("%02d", hour) + ":xx IST"));
        }
        return Optional.empty();
    }
}
