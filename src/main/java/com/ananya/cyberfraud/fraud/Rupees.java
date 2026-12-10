package com.ananya.cyberfraud.fraud;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Formats amounts the Indian way: ₹12,34,567. */
public final class Rupees {

    private Rupees() {
    }

    public static String format(BigDecimal amount) {
        long rupees = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        String digits = Long.toString(Math.abs(rupees));
        StringBuilder out = new StringBuilder();
        int len = digits.length();
        if (len <= 3) {
            out.append(digits);
        } else {
            String head = digits.substring(0, len - 3);
            String tail = digits.substring(len - 3);
            StringBuilder grouped = new StringBuilder();
            for (int i = head.length(); i > 0; i -= 2) {
                grouped.insert(0, head.substring(Math.max(0, i - 2), i));
                if (i - 2 > 0) {
                    grouped.insert(0, ',');
                }
            }
            out.append(grouped).append(',').append(tail);
        }
        return (rupees < 0 ? "-₹" : "₹") + out;
    }
}
