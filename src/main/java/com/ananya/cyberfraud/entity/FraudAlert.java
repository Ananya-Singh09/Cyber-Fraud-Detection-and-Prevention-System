package com.ananya.cyberfraud.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fraud_alerts")
public class FraudAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "transaction_id", unique = true)
    private Transaction transaction;

    @Enumerated(EnumType.STRING)
    private AlertStatus status = AlertStatus.OPEN;

    /** LOW / MEDIUM / HIGH / CRITICAL, from the risk score. */
    private String severity;

    private Instant createdAt;
    private String resolvedBy;
    private Instant resolvedAt;

    @Column(length = 1000)
    private String note;

    protected FraudAlert() {
    }

    public FraudAlert(Transaction transaction, String severity, Instant createdAt) {
        this.transaction = transaction;
        this.severity = severity;
        this.createdAt = createdAt;
    }

    public void resolve(AlertStatus status, String by, String note) {
        this.status = status;
        this.resolvedBy = by;
        this.resolvedAt = Instant.now();
        this.note = note;
    }

    public Long getId() { return id; }
    public Transaction getTransaction() { return transaction; }
    public AlertStatus getStatus() { return status; }
    public String getSeverity() { return severity; }
    public Instant getCreatedAt() { return createdAt; }
    public String getResolvedBy() { return resolvedBy; }
    public Instant getResolvedAt() { return resolvedAt; }
    public String getNote() { return note; }
}
