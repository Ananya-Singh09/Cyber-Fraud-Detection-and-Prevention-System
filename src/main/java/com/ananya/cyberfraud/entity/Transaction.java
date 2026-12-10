package com.ananya.cyberfraud.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    private String currency = "INR";
    private String merchant;

    @Enumerated(EnumType.STRING)
    private MerchantCategory merchantCategory;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String deviceId;
    private String ipAddress;
    private String country;
    private String city;
    private Double latitude;
    private Double longitude;

    @Column(nullable = false)
    private Instant createdAt;

    private int riskScore;

    @Enumerated(EnumType.STRING)
    private Decision decision;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "transaction_rule_hits", joinColumns = @JoinColumn(name = "transaction_id"))
    private List<RuleHit> ruleHits = new ArrayList<>();

    protected Transaction() {
    }

    public Transaction(AppUser user, BigDecimal amount, String merchant, MerchantCategory merchantCategory,
                       Channel channel, String deviceId, String ipAddress, String country, String city,
                       Double latitude, Double longitude, Instant createdAt) {
        this.user = user;
        this.amount = amount;
        this.merchant = merchant;
        this.merchantCategory = merchantCategory;
        this.channel = channel;
        this.deviceId = deviceId;
        this.ipAddress = ipAddress;
        this.country = country;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
        this.createdAt = createdAt;
    }

    public void applyAssessment(int riskScore, Decision decision, List<RuleHit> hits) {
        this.riskScore = riskScore;
        this.decision = decision;
        this.ruleHits = new ArrayList<>(hits);
    }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getMerchant() { return merchant; }
    public MerchantCategory getMerchantCategory() { return merchantCategory; }
    public Channel getChannel() { return channel; }
    public String getDeviceId() { return deviceId; }
    public String getIpAddress() { return ipAddress; }
    public String getCountry() { return country; }
    public String getCity() { return city; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Instant getCreatedAt() { return createdAt; }
    public int getRiskScore() { return riskScore; }
    public Decision getDecision() { return decision; }
    public List<RuleHit> getRuleHits() { return ruleHits; }
}
