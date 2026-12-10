package com.ananya.cyberfraud.fraud;

import java.util.Optional;

import com.ananya.cyberfraud.entity.RuleHit;

/** One independent fraud signal. Rules are Spring beans, so adding a rule is adding a class. */
public interface FraudRule {

    String code();

    /** Plain-English description shown on the Rules page. */
    String description();

    Optional<RuleHit> evaluate(TransactionContext ctx);
}
