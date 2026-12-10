package com.ananya.cyberfraud.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ananya.cyberfraud.dto.Dtos.TransactionRequest;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Channel;
import com.ananya.cyberfraud.entity.Decision;
import com.ananya.cyberfraud.entity.MerchantCategory;
import com.ananya.cyberfraud.entity.Role;
import com.ananya.cyberfraud.entity.Transaction;
import com.ananya.cyberfraud.repository.AppUserRepository;

/**
 * Generates realistic synthetic payments - normal everyday spending plus known fraud patterns -
 * and pushes them through the real fraud engine. Used to seed the demo and by the admin
 * "Simulate traffic" button. All data is synthetic.
 */
@Service
public class SimulatorService {

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    record Merchant(String name, MerchantCategory category, int minAmount, int maxAmount) {
    }

    record Planned(AppUser user, Instant at, TransactionRequest request) {
    }

    static final List<Merchant> EVERYDAY = List.of(
            new Merchant("BigBasket", MerchantCategory.GROCERY, 300, 3500),
            new Merchant("Zomato", MerchantCategory.FOOD, 150, 1200),
            new Merchant("Swiggy", MerchantCategory.FOOD, 150, 1100),
            new Merchant("Indian Oil", MerchantCategory.FUEL, 500, 3000),
            new Merchant("Amazon India", MerchantCategory.SHOPPING, 400, 6000),
            new Merchant("Flipkart", MerchantCategory.SHOPPING, 400, 7000),
            new Merchant("BSES Electricity", MerchantCategory.UTILITIES, 900, 4000),
            new Merchant("BookMyShow", MerchantCategory.ENTERTAINMENT, 250, 1500),
            new Merchant("Croma", MerchantCategory.ELECTRONICS, 1500, 25000),
            new Merchant("IRCTC", MerchantCategory.TRAVEL, 600, 4500));

    private final TransactionService transactions;
    private final AppUserRepository users;

    public SimulatorService(TransactionService transactions, AppUserRepository users) {
        this.transactions = transactions;
        this.users = users;
    }

    /** Replays {@code days} days of history for every customer, ending now. Returns how many were created. */
    @Transactional
    public int seedHistory(int days, long seed) {
        Random rnd = new Random(seed);
        List<AppUser> customers = users.findByRole(Role.CUSTOMER);
        List<Planned> plan = new ArrayList<>();
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(IST);

        for (AppUser c : customers) {
            for (int d = days; d >= 0; d--) {
                int count = rnd.nextInt(4); // 0-3 everyday payments a day
                for (int i = 0; i < count; i++) {
                    Instant at = today.minusDays(d).atTime(8 + rnd.nextInt(14), rnd.nextInt(60)).atZone(IST).toInstant();
                    if (at.isBefore(now)) {
                        plan.add(new Planned(c, at, everyday(c, rnd)));
                    }
                }
            }
        }
        // Fraud scenarios spread across the period, a few of them in the last two days.
        for (int i = 0; i < Math.max(4, customers.size() * 2); i++) {
            AppUser victim = customers.get(rnd.nextInt(customers.size()));
            int daysAgo = i < 3 ? rnd.nextInt(2) : 2 + rnd.nextInt(Math.max(1, days - 2));
            Instant start = today.minusDays(daysAgo).atTime(rnd.nextInt(24), rnd.nextInt(60)).atZone(IST).toInstant();
            if (start.isAfter(now.minus(Duration.ofHours(1)))) {
                start = now.minus(Duration.ofHours(2 + rnd.nextInt(10)));
            }
            plan.addAll(scenario(i % 4, victim, start, rnd));
        }

        plan.sort(Comparator.comparing(Planned::at));
        for (Planned p : plan) {
            transactions.process(p.user(), p.request(), p.at(), false);
        }
        return plan.size();
    }

    /** Live traffic for the admin "simulate" button: mostly normal payments, about one in five suspicious. */
    @Transactional
    public List<Transaction> simulateNow(int count) {
        Random rnd = new Random();
        List<AppUser> customers = users.findByRole(Role.CUSTOMER);
        List<Transaction> created = new ArrayList<>();
        Instant t = Instant.now().minusSeconds(count * 20L);
        int i = 0;
        while (created.size() < count && !customers.isEmpty()) {
            AppUser c = customers.get(rnd.nextInt(customers.size()));
            List<Planned> batch = rnd.nextInt(5) == 0 ? scenario(rnd.nextInt(4), c, t, rnd)
                    : List.of(new Planned(c, t, everyday(c, rnd)));
            for (Planned p : batch) {
                if (created.size() < count) {
                    created.add(transactions.process(p.user(), p.request(), p.at(), false));
                }
            }
            t = t.plusSeconds(20);
            if (++i > count * 3) {
                break;
            }
        }
        return created;
    }

    // ---------------------------------------------------------------- building blocks
    TransactionRequest everyday(AppUser c, Random rnd) {
        Merchant m = EVERYDAY.get(rnd.nextInt(EVERYDAY.size()));
        int amount = m.minAmount() + rnd.nextInt(m.maxAmount() - m.minAmount());
        Channel channel = rnd.nextInt(10) < 6 ? Channel.UPI : rnd.nextBoolean() ? Channel.CARD : Channel.NETBANKING;
        return request(c, amount, m.name(), m.category(), channel, deviceOf(c, rnd.nextInt(10) < 7 ? 0 : 1),
                "IN", c.getHomeCity());
    }

    List<Planned> scenario(int type, AppUser c, Instant start, Random rnd) {
        List<Planned> out = new ArrayList<>();
        String stolenDevice = "dev-" + Integer.toHexString(rnd.nextInt(0xffffff));
        switch (type) {
            case 0 -> { // card testing: tiny payments, then a big one
                for (int i = 0; i < 4; i++) {
                    out.add(new Planned(c, start.plusSeconds(60L * i), request(c, 10 + rnd.nextInt(80),
                            "QuickPay Store", MerchantCategory.SHOPPING, Channel.CARD, stolenDevice, "IN", c.getHomeCity())));
                }
                out.add(new Planned(c, start.plusSeconds(300), request(c, 45000 + rnd.nextInt(30000),
                        "Croma", MerchantCategory.ELECTRONICS, Channel.CARD, stolenDevice, "IN", c.getHomeCity())));
            }
            case 1 -> { // impossible travel: home city, then London 20 minutes later
                out.add(new Planned(c, start, request(c, 800 + rnd.nextInt(1500), "Zomato", MerchantCategory.FOOD,
                        Channel.UPI, deviceOf(c, 0), "IN", c.getHomeCity())));
                out.add(new Planned(c, start.plus(Duration.ofMinutes(20)), request(c, 38000 + rnd.nextInt(20000),
                        "Harrods London", MerchantCategory.SHOPPING, Channel.CARD, stolenDevice, "GB", "London")));
            }
            case 2 -> { // night-time crypto purchase from a new device
                Instant night = start.atZone(IST).withHour(2).withMinute(rnd.nextInt(60)).toInstant();
                out.add(new Planned(c, night, request(c, 85000 + rnd.nextInt(60000), "CoinFlash Exchange",
                        MerchantCategory.CRYPTO, Channel.NETBANKING, stolenDevice, "IN", c.getHomeCity())));
            }
            default -> { // foreign spending spree: many gift cards abroad in minutes
                for (int i = 0; i < 6; i++) {
                    out.add(new Planned(c, start.plusSeconds(70L * i), request(c, 4000 + rnd.nextInt(6000),
                            "GiftHub Dubai", MerchantCategory.GIFT_CARDS, Channel.CARD, stolenDevice, "AE", "Dubai")));
                }
            }
        }
        return out;
    }

    static String deviceOf(AppUser c, int n) {
        return "dev-" + c.getId() + (n == 0 ? "-phone" : "-laptop");
    }

    static TransactionRequest request(AppUser c, int amount, String merchant, MerchantCategory cat, Channel channel,
                                      String device, String country, String city) {
        double[] coords = Cities.coords(city);
        return new TransactionRequest(BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP), merchant, cat,
                channel, device, null, country, city, coords == null ? null : coords[0], coords == null ? null : coords[1]);
    }

    static boolean flagged(Transaction t) {
        return t.getDecision() != Decision.APPROVED;
    }
}
