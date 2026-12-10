package com.ananya.cyberfraud.service;

import java.util.LinkedHashMap;
import java.util.Map;

/** Coordinates for cities used by the demo data and the payment form. */
public final class Cities {

    public static final Map<String, double[]> KNOWN = new LinkedHashMap<>();

    static {
        KNOWN.put("Delhi", new double[] {28.6139, 77.2090});
        KNOWN.put("Mumbai", new double[] {19.0760, 72.8777});
        KNOWN.put("Bengaluru", new double[] {12.9716, 77.5946});
        KNOWN.put("Hyderabad", new double[] {17.3850, 78.4867});
        KNOWN.put("Chennai", new double[] {13.0827, 80.2707});
        KNOWN.put("Kolkata", new double[] {22.5726, 88.3639});
        KNOWN.put("Pune", new double[] {18.5204, 73.8567});
        KNOWN.put("Mathura", new double[] {27.4924, 77.6737});
        KNOWN.put("Lucknow", new double[] {26.8467, 80.9462});
        KNOWN.put("Jaipur", new double[] {26.9124, 75.7873});
        KNOWN.put("Dubai", new double[] {25.2048, 55.2708});
        KNOWN.put("London", new double[] {51.5072, -0.1276});
        KNOWN.put("Singapore", new double[] {1.3521, 103.8198});
        KNOWN.put("Lagos", new double[] {6.5244, 3.3792});
    }

    private Cities() {
    }

    public static double[] coords(String city) {
        for (Map.Entry<String, double[]> e : KNOWN.entrySet()) {
            if (e.getKey().equalsIgnoreCase(city)) {
                return e.getValue();
            }
        }
        return null;
    }
}
