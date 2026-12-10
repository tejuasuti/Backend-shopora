package com.shopora.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 190)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    public enum Role { ROLE_CUSTOMER, ROLE_ADMIN }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'ROLE_CUSTOMER'")
    private Role role = Role.ROLE_CUSTOMER;

    @Column(name = "session_version", nullable = false, columnDefinition = "bigint default 0")
    private long sessionVersion;

    @Column(name = "cart_json", columnDefinition = "TEXT")
    private String cartJson;

    @Column(name = "wishlist_json", columnDefinition = "TEXT")
    private String wishlistJson;

    public String getCartJson() { return cartJson; }
    public void setCartJson(String cartJson) { this.cartJson = cartJson; }
    public String getWishlistJson() { return wishlistJson; }
    public void setWishlistJson(String wishlistJson) { this.wishlistJson = wishlistJson; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public long getSessionVersion() { return sessionVersion; }
    public void revokeSessions() { sessionVersion++; }

    @Column(name = "otp_hash", length = 255)
    private String otpHash;

    @Column(name = "otp_expires_at")
    private Long otpExpiresAt;

    @Column(name = "otp_used", nullable = false)
    private boolean otpUsed = false;

    @Column(name = "otp_attempts", nullable = false)
    private int otpAttempts = 0;

    @Column(name = "last_otp_sent_at")
    private Long lastOtpSentAt;

    @Column(name = "reset_token_hash", length = 128)
    private String resetTokenHash;

    @Column(name = "reset_token_expires_at")
    private Long resetTokenExpiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getOtpHash() { return otpHash; }
    public void setOtpHash(String otpHash) { this.otpHash = otpHash; }

    public Long getOtpExpiresAt() { return otpExpiresAt; }
    public void setOtpExpiresAt(Long otpExpiresAt) { this.otpExpiresAt = otpExpiresAt; }

    public boolean isOtpUsed() { return otpUsed; }
    public void setOtpUsed(boolean otpUsed) { this.otpUsed = otpUsed; }

    public int getOtpAttempts() { return otpAttempts; }
    public void setOtpAttempts(int otpAttempts) { this.otpAttempts = otpAttempts; }

    public Long getLastOtpSentAt() { return lastOtpSentAt; }
    public void setLastOtpSentAt(Long lastOtpSentAt) { this.lastOtpSentAt = lastOtpSentAt; }

    public String getResetTokenHash() { return resetTokenHash; }
    public void setResetTokenHash(String resetTokenHash) { this.resetTokenHash = resetTokenHash; }

    public Long getResetTokenExpiresAt() { return resetTokenExpiresAt; }
    public void setResetTokenExpiresAt(Long resetTokenExpiresAt) { this.resetTokenExpiresAt = resetTokenExpiresAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
