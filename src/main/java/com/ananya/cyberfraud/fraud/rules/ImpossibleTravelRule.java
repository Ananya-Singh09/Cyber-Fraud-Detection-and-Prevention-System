package com.ananya.cyberfraud.fraud.rules;

import java.time.Duration;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.entity.Transaction;
import com.ananya.cyberfraud.fraud.FraudRule;
import com.ananya.cyberfraud.fraud.Geo;
import com.ananya.cyberfraud.fraud.TransactionContext;

@Component
public class ImpossibleTravelRule implements FraudRule {

    static final double MAX_KMH = 900;       // faster than a commercial flight
    static final double MIN_DISTANCE_KM = 300;

    public String code() { return "IMPOSSIBLE_TRAVEL"; }

    public String description() {
        return "Two payments from places too far apart to travel between in the time elapsed "
                + "(faster than 900 km/h) - the card or account is being used by two people.";
    }

    public Optional<RuleHit> evaluate(TransactionContext ctx) {
        if (ctx.latitude() == null || ctx.longitude() == null) {
            return Optional.empty();
        }
        for (Transaction prev : ctx.history()) {   // newest first: compare with the latest located payment
            if (prev.getLatitude() == null || prev.getLongitude() == null) {
                continue;
            }
            double km = Geo.km(prev.getLatitude(), prev.getLongitude(), ctx.latitude(), ctx.longitude());
            double hours = Math.max(Duration.between(prev.getCreatedAt(), ctx.at()).toSeconds() / 3600.0, 1 / 60.0);
            if (km >= MIN_DISTANCE_KM && km / hours > MAX_KMH) {
                long minutes = Math.round(hours * 60);
                return Optional.of(new RuleHit(code(), 40, String.format("%s → %s: %,.0f km in %d min",
                        prev.getCity(), ctx.city(), km, minutes)));
            }
            return Optional.empty();
        }
        return Optional.empty();
    }
}
