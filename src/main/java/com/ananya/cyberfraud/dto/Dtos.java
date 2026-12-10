package com.ananya.cyberfraud.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.AuditLog;
import com.ananya.cyberfraud.entity.BlocklistEntry;
import com.ananya.cyberfraud.entity.Channel;
import com.ananya.cyberfraud.entity.FraudAlert;
import com.ananya.cyberfraud.entity.MerchantCategory;
import com.ananya.cyberfraud.entity.RuleHit;
import com.ananya.cyberfraud.entity.Transaction;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class Dtos {

    private Dtos() {
    }

    // ---------------------------------------------------------------- auth
    public record RegisterRequest(@NotBlank @Size(max = 80) String fullName,
                                  @NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, max = 72) String password,
                                  @Size(max = 60) String homeCity) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record UserDto(Long id, String fullName, String email, String role, String homeCity, String homeCountry) {
        public static UserDto of(AppUser u) {
            return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getRole().name(), u.getHomeCity(),
                    u.getHomeCountry());
        }
    }

    public record AuthResponse(String token, UserDto user) {
    }

    // ---------------------------------------------------------------- transactions
    public record TransactionRequest(
            @NotNull @DecimalMin("1.00") @DecimalMax("10000000.00") BigDecimal amount,
            @NotBlank @Size(max = 80) String merchant,
            @NotNull MerchantCategory merchantCategory,
            @NotNull Channel channel,
            @NotBlank @Size(max = 64) String deviceId,
            @Size(max = 45) String ipAddress,
            @NotBlank @Size(max = 2) String country,
            @NotBlank @Size(max = 60) String city,
            Double latitude,
            Double longitude) {
    }

    public record RuleHitDto(String code, int points, String reason) {
        static RuleHitDto of(RuleHit h) {
            return new RuleHitDto(h.getCode(), h.getPoints(), h.getReason());
        }
    }

    public record TransactionDto(Long id, String customer, String customerEmail, BigDecimal amount, String currency,
                                 String merchant, String merchantCategory, String channel, String deviceId,
                                 String ipAddress, String country, String city, Instant createdAt, int riskScore,
                                 String decision, List<RuleHitDto> ruleHits) {
        public static TransactionDto of(Transaction t) {
            return new TransactionDto(t.getId(), t.getUser().getFullName(), t.getUser().getEmail(), t.getAmount(),
                    t.getCurrency(), t.getMerchant(), t.getMerchantCategory().name(), t.getChannel().name(),
                    t.getDeviceId(), t.getIpAddress(), t.getCountry(), t.getCity(), t.getCreatedAt(), t.getRiskScore(),
                    t.getDecision().name(), t.getRuleHits().stream().map(RuleHitDto::of).toList());
        }
    }

    public record PageDto<T>(List<T> items, int page, int size, long total) {
    }

    // ---------------------------------------------------------------- alerts
    public record AlertDto(Long id, String status, String severity, Instant createdAt, String resolvedBy,
                           Instant resolvedAt, String note, TransactionDto transaction) {
        public static AlertDto of(FraudAlert a) {
            return new AlertDto(a.getId(), a.getStatus().name(), a.getSeverity(), a.getCreatedAt(), a.getResolvedBy(),
                    a.getResolvedAt(), a.getNote(), TransactionDto.of(a.getTransaction()));
        }
    }

    public record ResolveRequest(@NotNull com.ananya.cyberfraud.entity.AlertStatus status, @Size(max = 1000) String note) {
    }

    // ---------------------------------------------------------------- admin
    public record BlocklistRequest(@NotNull BlocklistEntry.Type type, @NotBlank @Size(max = 120) String value,
                                   @Size(max = 200) String reason) {
    }

    public record BlocklistDto(Long id, String type, String value, String reason, String addedBy, Instant createdAt) {
        public static BlocklistDto of(BlocklistEntry e) {
            return new BlocklistDto(e.getId(), e.getType().name(), e.getEntryValue(), e.getReason(), e.getAddedBy(),
                    e.getCreatedAt());
        }
    }

    public record AuditDto(Long id, String actor, String action, String details, Instant createdAt) {
        public static AuditDto of(AuditLog a) {
            return new AuditDto(a.getId(), a.getActor(), a.getAction(), a.getDetails(), a.getCreatedAt());
        }
    }

    public record RuleDto(String code, String description) {
    }

    public record RulesResponse(int reviewThreshold, int blockThreshold, List<RuleDto> rules) {
    }

    // ---------------------------------------------------------------- dashboard
    public record DailyPoint(String date, long approved, long review, long blocked) {
    }

    public record DashboardDto(long transactions, long approved, long review, long blocked, long openAlerts,
                               BigDecimal blockedAmount, BigDecimal totalAmount, double blockRatePct,
                               List<DailyPoint> daily, List<Map<String, Object>> topRules,
                               List<TransactionDto> latestFlagged) {
    }

    public record ErrorDto(String error) {
    }
}
