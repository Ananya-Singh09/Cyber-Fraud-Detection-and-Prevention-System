package com.ananya.cyberfraud.config;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.ananya.cyberfraud.dto.Dtos.ResolveRequest;
import com.ananya.cyberfraud.entity.AlertStatus;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Role;
import com.ananya.cyberfraud.repository.AppUserRepository;
import com.ananya.cyberfraud.repository.FraudAlertRepository;
import com.ananya.cyberfraud.service.AlertService;
import com.ananya.cyberfraud.service.Cities;
import com.ananya.cyberfraud.service.SimulatorService;

/**
 * On an empty database (and when seed.demo=true): creates demo accounts and three weeks of
 * synthetic payment history, then resolves older alerts the way an analyst would.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final SimulatorService simulator;
    private final FraudAlertRepository alerts;
    private final AlertService alertService;
    private final boolean enabled;

    public DataSeeder(AppUserRepository users, PasswordEncoder encoder, SimulatorService simulator,
                      FraudAlertRepository alerts, AlertService alertService,
                      @Value("${seed.demo:true}") boolean enabled) {
        this.users = users;
        this.encoder = encoder;
        this.simulator = simulator;
        this.alerts = alerts;
        this.alertService = alertService;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled || users.count() > 0) {
            return;
        }
        user("Admin", "admin@cyberfraud.demo", "Admin@123", Role.ADMIN, "Delhi");
        AppUser analyst = user("Priya Analyst", "analyst@cyberfraud.demo", "Analyst@123", Role.ANALYST, "Bengaluru");
        user("Riya Sharma", "riya@cyberfraud.demo", "Customer@123", Role.CUSTOMER, "Mathura");
        user("Arjun Mehta", "arjun@cyberfraud.demo", "Customer@123", Role.CUSTOMER, "Mumbai");
        user("Kavya Iyer", "kavya@cyberfraud.demo", "Customer@123", Role.CUSTOMER, "Chennai");
        user("Rohan Gupta", "rohan@cyberfraud.demo", "Customer@123", Role.CUSTOMER, "Delhi");
        user("Sneha Reddy", "sneha@cyberfraud.demo", "Customer@123", Role.CUSTOMER, "Hyderabad");
        user("Aman Verma", "aman@cyberfraud.demo", "Customer@123", Role.CUSTOMER, "Lucknow");

        int created = simulator.seedHistory(21, 42L);

        // Alerts older than two days have been worked by the analyst; recent ones stay open.
        Instant cutoff = Instant.now().minus(Duration.ofDays(2));
        alerts.findTop200ByStatusOrderByCreatedAtDesc(AlertStatus.OPEN).stream()
                .filter(a -> a.getCreatedAt().isBefore(cutoff))
                .forEach(a -> alertService.resolve(a.getId(), new ResolveRequest(
                        a.getTransaction().getRiskScore() >= 70 ? AlertStatus.CONFIRMED_FRAUD : AlertStatus.FALSE_POSITIVE,
                        a.getTransaction().getRiskScore() >= 70 ? "Customer confirmed they did not make this payment."
                                : "Customer confirmed the payment by phone."), analyst));
        log.info("Seeded demo data: {} users, {} transactions", users.count(), created);
    }

    private AppUser user(String name, String email, String password, Role role, String city) {
        double[] c = Cities.coords(city);
        return users.save(new AppUser(name, email, encoder.encode(password), role, city, "IN", c[0], c[1]));
    }
}
