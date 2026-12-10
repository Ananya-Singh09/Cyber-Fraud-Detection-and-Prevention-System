package com.ananya.cyberfraud.fraud.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.entity.Transaction;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.Rupees;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class HighAmountRule implements FraudRule {

    static final BigDecimal VERY_LARGE = new BigDecimal("200000");
    static final BigDecimal LARGE_NO_HISTORY = new BigDecimal("50000");
    static final BigDecimal MIN_FOR_SPIKE = new BigDecimal("5000");

    public String code() { return "HIGH_AMOUNT"; }

    public String description() {
        return "Amount is far above this customer's normal spending (5x their 30-day average), "
                + "or very large in absolute terms (over ₹2,00,000).";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        BigDecimal amount = ctx.amount();
        if (amount.compareTo(VERY_LARGE) > 0) {
            return Optional.of(new RuleHit(code(), 35, "Very large amount " + Rupees.format(amount)));
        }
        if (ctx.history().size() >= 3) {
            BigDecimal total = ctx.history().stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avg = total.divide(BigDecimal.valueOf(ctx.history().size()), 2, RoundingMode.HALF_UP);
            if (amount.compareTo(MIN_FOR_SPIKE) > 0 && avg.signum() > 0
                    && amount.compareTo(avg.multiply(BigDecimal.valueOf(5))) > 0) {
                BigDecimal ratio = amount.divide(avg, 1, RoundingMode.HALF_UP);
                return Optional.of(new RuleHit(code(), 30, Rupees.format(amount) + " is " + ratio
                        + "x this customer's 30-day average of " + Rupees.format(avg)));
            }
        } else if (amount.compareTo(LARGE_NO_HISTORY) > 0) {
            return Optional.of(new RuleHit(code(), 20,
                    "Large amount " + Rupees.format(amount) + " from a customer with little history"));
        }
        return Optional.empty();
    }
}
