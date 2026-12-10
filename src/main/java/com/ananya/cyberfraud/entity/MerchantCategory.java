package com.ananya.cyberfraud.entity;

public enum MerchantCategory {
    GROCERY, FOOD, FUEL, ELECTRONICS, TRAVEL, UTILITIES, SHOPPING, ENTERTAINMENT, GAMBLING, CRYPTO, GIFT_CARDS;

    public boolean isHighRisk() {
        return this == GAMBLING || this == CRYPTO || this == GIFT_CARDS;
    }
}
