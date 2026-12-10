package com.ananya.cyberfraud.fraud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.Decision;
import com.ananya.cyberfraud.entity.RuleHit;

/**
 * Runs every rule, adds up the points (capped at 100) and turns the score into a decision:
 * score >= block threshold -> BLOCKED, >= review threshold -> REVIEW (held for an analyst), else APPROVED.
 */
@Component
public class FraudEngine {

    public record Assessment(int score, Decision decision, List<RuleHit> hits) {
    }

    private final List<FraudRule> rules;
    private final int reviewThreshold;
    private final int blockThreshold;

    public FraudEngine(List<FraudRule> rules,
                       @Value("${fraud.threshold.review:40}") int reviewThreshold,
                       @Value("${fraud.threshold.block:70}") int blockThreshold) {
        this.rules = rules;
        this.reviewThreshold = reviewThreshold;
        this.blockThreshold = blockThreshold;
    }

    public Assessment assess(TransactionContext ctx) {
        List<RuleHit> hits = new ArrayList<>();
        for (FraudRule rule : rules) {
            rule.evaluate(ctx).ifPresent(hits::add);
        }
        hits.sort(Comparator.comparingInt(RuleHit::getPoints).reversed());
        int score = Math.min(100, hits.stream().mapToInt(RuleHit::getPoints).sum());
        Decision decision = score >= blockThreshold ? Decision.BLOCKED
                : score >= reviewThreshold ? Decision.REVIEW : Decision.APPROVED;
        return new Assessment(score, decision, hits);
    }

    public List<FraudRule> rules() {
        return rules;
    }

    public int reviewThreshold() {
        return reviewThreshold;
    }

    public int blockThreshold() {
        return blockThreshold;
    }

    public static String severityFor(int score) {
        if (score >= 85) return "CRITICAL";
        if (score >= 70) return "HIGH";
        if (score >= 55) return "MEDIUM";
        return "LOW";
    }
}
