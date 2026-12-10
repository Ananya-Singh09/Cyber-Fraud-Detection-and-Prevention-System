package com.ananya.cyberfraud.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "blocklist")
public class BlocklistEntry {

    public enum Type { MERCHANT, DEVICE, IP }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    @Column(nullable = false)
    private String entryValue;

    private String reason;
    private String addedBy;
    private Instant createdAt = Instant.now();

    protected BlocklistEntry() {
    }

    public BlocklistEntry(Type type, String entryValue, String reason, String addedBy) {
        this.type = type;
        this.entryValue = entryValue;
        this.reason = reason;
        this.addedBy = addedBy;
    }

    public Long getId() { return id; }
    public Type getType() { return type; }
    public String getEntryValue() { return entryValue; }
    public String getReason() { return reason; }
    public String getAddedBy() { return addedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
