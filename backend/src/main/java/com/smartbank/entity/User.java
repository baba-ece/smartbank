package com.smartbank.entity;

import com.smartbank.enums.Role;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Abstract base class for all SmartBank system users.
 * Demonstrates Abstraction, Encapsulation, and JOINED Inheritance
 * extended by Customer, BankEmployee, and Admin.
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_username", columnList = "username"),
        @Index(name = "idx_users_email", columnList = "email")
})
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "user_type", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String username;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(nullable = false)
    private boolean locked = false;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "lock_until")
    private LocalDateTime lockUntil;

    @Column(name = "password_reset_token", length = 120)
    private String passwordResetToken;

    @Column(name = "password_reset_expiry")
    private LocalDateTime passwordResetExpiry;

    protected User() {
    }

    /**
     * Polymorphic portal identifier overridden by concrete user subclasses.
     */
    public abstract String getPortalType();

    /**
     * Polymorphic authorization/role summary overridden by concrete user subclasses.
     */
    public abstract String getAccessScopeSummary();

    public boolean isTemporarilyLocked() {
        return locked && lockUntil != null && lockUntil.isAfter(LocalDateTime.now());
    }

    public boolean isLockExpired() {
        return locked && (lockUntil == null || lockUntil.isBefore(LocalDateTime.now()));
    }

    public int recordFailedLoginAttempt(int maxAttempts, int lockMinutes) {
        this.failedLoginAttempts += 1;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.locked = true;
            this.lockUntil = LocalDateTime.now().plusMinutes(lockMinutes);
        }
        return this.failedLoginAttempts;
    }

    public void resetLoginSecurityState() {
        this.failedLoginAttempts = 0;
        this.locked = false;
        this.lockUntil = null;
    }

    public void issuePasswordResetToken(String token, int validMinutes) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Password reset token cannot be blank");
        }
        this.passwordResetToken = token;
        this.passwordResetExpiry = LocalDateTime.now().plusMinutes(validMinutes);
    }

    public void completePasswordReset(String encodedPasswordHash) {
        updatePasswordHash(encodedPasswordHash);
        this.passwordResetToken = null;
        this.passwordResetExpiry = null;
        resetLoginSecurityState();
    }

    public void updatePasswordHash(String encodedPasswordHash) {
        if (encodedPasswordHash == null || encodedPasswordHash.isBlank()) {
            throw new IllegalArgumentException("Encoded password hash cannot be blank");
        }
        this.passwordHash = encodedPasswordHash;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { updatePasswordHash(passwordHash); }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }

    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public void setFailedLoginAttempts(int failedLoginAttempts) { this.failedLoginAttempts = failedLoginAttempts; }

    public LocalDateTime getLockUntil() { return lockUntil; }
    public void setLockUntil(LocalDateTime lockUntil) { this.lockUntil = lockUntil; }

    public String getPasswordResetToken() { return passwordResetToken; }
    public void setPasswordResetToken(String passwordResetToken) { this.passwordResetToken = passwordResetToken; }

    public LocalDateTime getPasswordResetExpiry() { return passwordResetExpiry; }
    public void setPasswordResetExpiry(LocalDateTime passwordResetExpiry) { this.passwordResetExpiry = passwordResetExpiry; }
}
