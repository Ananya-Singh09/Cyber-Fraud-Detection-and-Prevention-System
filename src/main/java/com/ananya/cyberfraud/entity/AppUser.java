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
@Table(name = "app_users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    private String homeCity;
    private String homeCountry;
    private Double homeLat;
    private Double homeLon;
    private Instant createdAt = Instant.now();

    protected AppUser() {
    }

    public AppUser(String fullName, String email, String passwordHash, Role role, String homeCity, String homeCountry,
                   Double homeLat, Double homeLon) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.homeCity = homeCity;
        this.homeCountry = homeCountry;
        this.homeLat = homeLat;
        this.homeLon = homeLon;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public String getHomeCity() { return homeCity; }
    public String getHomeCountry() { return homeCountry; }
    public Double getHomeLat() { return homeLat; }
    public Double getHomeLon() { return homeLon; }
    public Instant getCreatedAt() { return createdAt; }
}
