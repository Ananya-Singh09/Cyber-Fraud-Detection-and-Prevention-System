package com.ananya.cyberfraud.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One fraud rule that fired for a transaction, with its points and a human-readable reason. */
@Embeddable
public class RuleHit {

    private String code;
    private int points;

    @Column(length = 500)
    private String reason;

    protected RuleHit() {
    }

    public RuleHit(String code, int points, String reason) {
        this.code = code;
        this.points = points;
        this.reason = reason;
    }

    public String getCode() { return code; }
    public int getPoints() { return points; }
    public String getReason() { return reason; }
}
