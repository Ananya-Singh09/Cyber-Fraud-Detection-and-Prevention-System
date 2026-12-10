package com.ananya.cyberfraud.fraud;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Channel;
import com.ananya.cyberfraud.entity.Decision;
import com.ananya.cyberfraud.entity.MerchantCategory;
import com.ananya.cyberfraud.entity.Role;
import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.entity.Transaction;
import com.ananya.cyberfraud.fraud.rules.BlocklistRule;
import com.ananya.cyberfraud.fraud.rules.CardTestingRule;
import com.ananya.cyberfraud.fraud.rules.ForeignLocationRule;
import com.ananya.cyberfraud.fraud.rules.HighAmountRule;
import com.ananya.cyberfraud.fraud.rules.ImpossibleTravelRule;
import com.ananya.cyberfraud.fraud.rules.NewDeviceRule;
import com.ananya.cyberfraud.fraud.rules.OddHourRule;
import com.ananya.cyberfraud.fraud.rules.RiskyMerchantRule;
import com.ananya.cyberfraud.fraud.rules.VelocityRule;

class FraudEngineTest {

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    static final Instant NOON = ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, IST).toInstant();
    static final AppUser RIYA = new AppUser("Riya", "riya@x", "h", Role.CUSTOMER, "Mathura", "IN", 27.49, 77.67);

    final FraudEngine engine = new FraudEngine(List.of(new HighAmountRule(), new VelocityRule(), new CardTestingRule(),
            new NewDeviceRule(), new ForeignLocationRule(), new ImpossibleTravelRule(), new OddHourRule(),
            new RiskyMerchantRule(), new BlocklistRule()), 40, 70);

    static Transaction past(int amount, Instant at, String city, double lat, double lon) {
        return new Transaction(RIYA, BigDecimal.valueOf(amount), "Shop", MerchantCategory.GROCERY, Channel.UPI,
                "dev-phone", null, "IN", city, lat, lon, at);
    }

    static List<Transaction> normalHistory() {
        List<Transaction> h = new ArrayList<>();
        for (int d = 1; d <= 10; d++) {
            h.add(past(1000, NOON.minusSeconds(86400L * d), "Mathura", 27.49, 77.67));
        }
        return h;
    }

    static TransactionContext ctx(int amount, MerchantCategory cat, String device, String country, String city,
                                  double lat, double lon, Instant at, List<Transaction> history, boolean deviceSeen,
                                  List<String> blocklisted) {
        return new TransactionContext(RIYA, BigDecimal.valueOf(amount), "Merchant", cat, Channel.UPI, device, null,
                country, city, lat, lon, at, history, deviceSeen, blocklisted);
    }

    static List<String> codes(FraudEngine.Assessment a) {
        return a.hits().stream().map(RuleHit::getCode).toList();
    }

    @Test
    void normalPaymentIsApproved() {
        var a = engine.assess(ctx(1200, MerchantCategory.FOOD, "dev-phone", "IN", "Mathura", 27.49, 77.67, NOON,
                normalHistory(), true, List.of()));
        assertThat(a.decision()).isEqualTo(Decision.APPROVED);
        assertThat(a.hits()).isEmpty();
        assertThat(a.score()).isZero();
    }

    @Test
    void spendingSpikeOnNewDeviceIsHeldForReview() {
        var a = engine.assess(ctx(30000, MerchantCategory.ELECTRONICS, "dev-new", "IN", "Mathura", 27.49, 77.67, NOON,
                normalHistory(), false, List.of()));
        assertThat(codes(a)).containsExactlyInAnyOrder("HIGH_AMOUNT", "NEW_DEVICE");
        assertThat(a.score()).isEqualTo(55);
        assertThat(a.decision()).isEqualTo(Decision.REVIEW);
    }

    @Test
    void impossibleTravelToLondonIsBlocked() {
        List<Transaction> h = normalHistory();
        h.add(0, past(800, NOON.minusSeconds(20 * 60), "Mathura", 27.49, 77.67)); // 20 minutes ago at home
        var a = engine.assess(ctx(40000, MerchantCategory.SHOPPING, "dev-x", "GB", "London", 51.50, -0.12, NOON,
                h, false, List.of()));
        assertThat(codes(a)).contains("IMPOSSIBLE_TRAVEL", "FOREIGN_LOCATION", "NEW_DEVICE", "HIGH_AMOUNT");
        assertThat(a.decision()).isEqualTo(Decision.BLOCKED);
        assertThat(a.score()).isEqualTo(100); // capped
        assertThat(a.hits().get(0).getCode()).isEqualTo("IMPOSSIBLE_TRAVEL"); // strongest signal first
    }

    @Test
    void cardTestingDetected() {
        List<Transaction> h = new ArrayList<>(normalHistory());
        h.add(0, past(20, NOON.minusSeconds(120), "Mathura", 27.49, 77.67));
        h.add(0, past(35, NOON.minusSeconds(60), "Mathura", 27.49, 77.67));
        var a = engine.assess(ctx(15, MerchantCategory.SHOPPING, "dev-phone", "IN", "Mathura", 27.49, 77.67, NOON,
                h, true, List.of()));
        assertThat(codes(a)).containsExactly("CARD_TESTING");
    }

    @Test
    void velocityNeedsMoreThanFiveInTenMinutes() {
        List<Transaction> h = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            h.add(past(500, NOON.minusSeconds(60L * i), "Mathura", 27.49, 77.67));
        }
        var a = engine.assess(ctx(500, MerchantCategory.FOOD, "dev-phone", "IN", "Mathura", 27.49, 77.67, NOON,
                h, true, List.of()));
        assertThat(codes(a)).contains("VELOCITY");
        var b = engine.assess(ctx(500, MerchantCategory.FOOD, "dev-phone", "IN", "Mathura", 27.49, 77.67, NOON,
                h.subList(0, 4), true, List.of()));
        assertThat(codes(b)).doesNotContain("VELOCITY");
    }

    @Test
    void nightCryptoFromNewDevice() {
        Instant twoAm = ZonedDateTime.of(2026, 12, 1, 2, 15, 0, 0, IST).toInstant();
        var a = engine.assess(ctx(90000, MerchantCategory.CRYPTO, "dev-new", "IN", "Mathura", 27.49, 77.67, twoAm,
                normalHistory(), false, List.of()));
        assertThat(codes(a)).contains("ODD_HOUR", "RISKY_MERCHANT", "NEW_DEVICE", "HIGH_AMOUNT");
        assertThat(a.decision()).isEqualTo(Decision.BLOCKED);
    }

    @Test
    void blocklistAlwaysBlocks() {
        var a = engine.assess(ctx(100, MerchantCategory.FOOD, "dev-phone", "IN", "Mathura", 27.49, 77.67, NOON,
                normalHistory(), true, List.of("device dev-phone")));
        assertThat(a.decision()).isEqualTo(Decision.BLOCKED);
        assertThat(a.score()).isEqualTo(100);
    }

    @Test
    void firstPaymentOfNewCustomerIsNotPunished() {
        var a = engine.assess(ctx(2000, MerchantCategory.GROCERY, "dev-1", "IN", "Mathura", 27.49, 77.67, NOON,
                List.of(), false, List.of()));
        assertThat(a.decision()).isEqualTo(Decision.APPROVED);
    }

    @Test
    void rupeeFormattingUsesIndianGrouping() {
        assertThat(Rupees.format(new BigDecimal("1234567"))).isEqualTo("₹12,34,567");
        assertThat(Rupees.format(new BigDecimal("999"))).isEqualTo("₹999");
        assertThat(Rupees.format(new BigDecimal("100000"))).isEqualTo("₹1,00,000");
    }

    @Test
    void severityBands() {
        assertThat(FraudEngine.severityFor(100)).isEqualTo("CRITICAL");
        assertThat(FraudEngine.severityFor(72)).isEqualTo("HIGH");
        assertThat(FraudEngine.severityFor(60)).isEqualTo("MEDIUM");
        assertThat(FraudEngine.severityFor(45)).isEqualTo("LOW");
    }
}
