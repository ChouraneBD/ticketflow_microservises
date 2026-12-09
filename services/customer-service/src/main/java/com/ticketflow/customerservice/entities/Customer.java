package com.ticketflow.customerservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String keycloakSub;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    private String phone;

    @Column(nullable = false)
    private boolean emailEnabled = true;

    @Column(nullable = false)
    private boolean telegramEnabled = false;

    @Column(nullable = false)
    private boolean marketingOptOut = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CustomerStatus status = CustomerStatus.ACTIVE;

    private Instant closedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Customer() {
    }

    public Customer(String firstName, String lastName, String email, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
    }

    public static Customer fromOidc(String keycloakSub, String firstName, String lastName, String email) {
        Customer c = new Customer(
                firstName != null && !firstName.isBlank() ? firstName : "TicketFlow",
                lastName != null && !lastName.isBlank() ? lastName : "User",
                email,
                null
        );
        c.keycloakSub = keycloakSub;
        return c;
    }

    public void update(String firstName, String lastName, String email, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
    }

    public void patchProfile(String firstName, String lastName, String phone) {
        if (firstName != null && !firstName.isBlank()) {
            this.firstName = firstName.trim();
        }
        if (lastName != null && !lastName.isBlank()) {
            this.lastName = lastName.trim();
        }
        if (phone != null) {
            this.phone = phone.isBlank() ? null : phone.trim();
        }
    }

    public void updatePreferences(Boolean emailEnabled, Boolean telegramEnabled, Boolean marketingOptOut) {
        if (emailEnabled != null) {
            this.emailEnabled = emailEnabled;
        }
        if (telegramEnabled != null) {
            this.telegramEnabled = telegramEnabled;
        }
        if (marketingOptOut != null) {
            this.marketingOptOut = marketingOptOut;
        }
    }

    public void closeAndAnonymize() {
        this.status = CustomerStatus.CLOSED;
        this.closedAt = Instant.now();
        this.firstName = "Deleted";
        this.lastName = "User";
        this.email = "closed-" + this.id + "@anonymized.ticketflow";
        this.phone = null;
        this.emailEnabled = false;
        this.telegramEnabled = false;
        this.marketingOptOut = true;
    }

    public void linkKeycloakSub(String keycloakSub) {
        this.keycloakSub = keycloakSub;
    }

    public Long getId() { return id; }
    public String getKeycloakSub() { return keycloakSub; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public boolean isTelegramEnabled() { return telegramEnabled; }
    public boolean isMarketingOptOut() { return marketingOptOut; }
    public CustomerStatus getStatus() { return status; }
    public Instant getClosedAt() { return closedAt; }
    public Instant getCreatedAt() { return createdAt; }
}