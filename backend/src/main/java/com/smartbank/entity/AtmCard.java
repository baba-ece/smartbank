package com.smartbank.entity;

import com.smartbank.enums.CardStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Virtual ATM Debit Card linked 1-to-1 with an Account.
 * Encapsulates PIN lock state, failed attempts, and card activation lifecycle.
 */
@Entity
@Table(name = "atm_cards", indexes = {
        @Index(name = "idx_cards_number", columnList = "card_number")
})
public class AtmCard extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;

    @Column(name = "card_number", nullable = false, unique = true, length = 20)
    private String cardNumber;

    @Column(name = "card_holder_name", nullable = false, length = 120)
    private String cardHolderName;

    @Column(name = "expiry_date", nullable = false, length = 10)
    private String expiryDate;

    @Column(name = "pin_hash", length = 255)
    private String pinHash;

    @Column(name = "pin_set", nullable = false)
    private boolean pinSet = false;

    @Column(name = "failed_pin_attempts", nullable = false)
    private int failedPinAttempts = 0;

    @Column(name = "pin_locked_until")
    private LocalDateTime pinLockedUntil;

    @Enumerated(EnumType.STRING)
    @Column(name = "card_status", nullable = false, length = 20)
    private CardStatus cardStatus = CardStatus.ACTIVE;

    public boolean isPinTemporarilyLocked() {
        return pinLockedUntil != null && pinLockedUntil.isAfter(LocalDateTime.now());
    }

    public boolean isPinLockExpired() {
        return pinLockedUntil != null && pinLockedUntil.isBefore(LocalDateTime.now());
    }

    public int recordFailedPinAttempt(int maxPinAttempts, int pinLockMinutes) {
        this.failedPinAttempts += 1;
        if (this.failedPinAttempts >= maxPinAttempts) {
            this.pinLockedUntil = LocalDateTime.now().plusMinutes(pinLockMinutes);
            this.cardStatus = CardStatus.BLOCKED;
        }
        return Math.max(0, maxPinAttempts - this.failedPinAttempts);
    }

    public void resetPinLockout() {
        this.failedPinAttempts = 0;
        this.pinLockedUntil = null;
        if (this.cardStatus == CardStatus.BLOCKED) {
            this.cardStatus = CardStatus.ACTIVE;
        }
    }

    public void updateEncodedPin(String encodedPinHash) {
        if (encodedPinHash == null || encodedPinHash.isBlank()) {
            throw new IllegalArgumentException("PIN hash cannot be blank");
        }
        this.pinHash = encodedPinHash;
        this.pinSet = true;
        resetPinLockout();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Account getAccount() { return account; }
    public void setAccount(Account account) { this.account = account; }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }

    public String getCardHolderName() { return cardHolderName; }
    public void setCardHolderName(String cardHolderName) { this.cardHolderName = cardHolderName; }

    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }

    public boolean isPinSet() { return pinSet; }
    public void setPinSet(boolean pinSet) { this.pinSet = pinSet; }

    public int getFailedPinAttempts() { return failedPinAttempts; }
    public void setFailedPinAttempts(int failedPinAttempts) { this.failedPinAttempts = failedPinAttempts; }

    public LocalDateTime getPinLockedUntil() { return pinLockedUntil; }
    public void setPinLockedUntil(LocalDateTime pinLockedUntil) { this.pinLockedUntil = pinLockedUntil; }

    public CardStatus getCardStatus() { return cardStatus; }
    public void setCardStatus(CardStatus cardStatus) { this.cardStatus = cardStatus; }
}
