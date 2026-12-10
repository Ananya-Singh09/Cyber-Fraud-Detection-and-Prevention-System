package com.ananya.cyberfraud.fraud;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Channel;
import com.ananya.cyberfraud.entity.MerchantCategory;
import com.ananya.cyberfraud.entity.Transaction;

/**
 * Everything a rule may look at when scoring one incoming transaction.
 *
 * @param history         the customer's earlier transactions in the last 30 days, newest first
 * @param deviceSeenBefore whether this device has been used by the customer before
 * @param blocklisted     which of merchant / device / IP are on the blocklist (empty if none)
 */
public record TransactionContext(
        AppUser user,
        BigDecimal amount,
        String merchant,
        MerchantCategory category,
        Channel channel,
        String deviceId,
        String ipAddress,
        String country,
        String city,
        Double latitude,
        Double longitude,
        Instant at,
        List<Transaction> history,
        boolean deviceSeenBefore,
        List<String> blocklisted) {
}
