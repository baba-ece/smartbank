package com.smartbank.service.impl;

import com.smartbank.dto.atm.CardStatusDto;
import com.smartbank.dto.atm.ChangePinRequest;
import com.smartbank.dto.atm.SetPinRequest;
import com.smartbank.entity.Account;
import com.smartbank.entity.AtmCard;
import com.smartbank.entity.Customer;
import com.smartbank.entity.User;
import com.smartbank.enums.CardStatus;
import com.smartbank.enums.NotificationCategory;
import com.smartbank.exception.BadRequestException;
import com.smartbank.exception.InvalidPinException;
import com.smartbank.exception.PinLockedException;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.AccountRepository;
import com.smartbank.repository.AtmCardRepository;
import com.smartbank.repository.CustomerRepository;
import com.smartbank.repository.UserRepository;
import com.smartbank.service.AuditLogService;
import com.smartbank.service.NotificationService;
import com.smartbank.service.PinService;
import com.smartbank.util.BankingUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PinServiceImpl implements PinService {

    private final AtmCardRepository atmCardRepository;
    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PinAttemptTracker pinAttemptTracker;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public PinServiceImpl(
            AtmCardRepository atmCardRepository,
            AccountRepository accountRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            PinAttemptTracker pinAttemptTracker,
            NotificationService notificationService,
            AuditLogService auditLogService) {
        this.atmCardRepository = atmCardRepository;
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.pinAttemptTracker = pinAttemptTracker;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public CardStatusDto getCardStatus(Long userId) {
        AtmCard card = getCardForUser(userId);
        return new CardStatusDto(
                BankingUtils.maskCardNumber(card.getCardNumber()),
                card.getCardNumber(),
                card.getCardHolderName(),
                card.getExpiryDate(),
                card.isPinSet(),
                card.getCardStatus().name(),
                card.getFailedPinAttempts(),
                card.getPinLockedUntil()
        );
    }

    @Override
    @Transactional
    public void setInitialPin(Long userId, SetPinRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadRequestException("INVALID_PASSWORD", "Account password is incorrect");
        }
        AtmCard card = getCardForUser(userId);
        if (card.isPinSet()) {
            throw new BadRequestException("PIN_ALREADY_SET", "ATM PIN is already set. Use Change PIN instead.");
        }
        card.setPinHash(passwordEncoder.encode(request.newPin()));
        card.setPinSet(true);
        card.setFailedPinAttempts(0);
        card.setPinLockedUntil(null);
        card.setCardStatus(CardStatus.ACTIVE);
        atmCardRepository.save(card);

        notificationService.notify(user, "ATM PIN Activated",
                "Your 4-digit ATM PIN has been set successfully.", NotificationCategory.SECURITY);
        auditLogService.log(userId, user.getUsername(), user.getRole().name(),
                "SET_ATM_PIN", "ATM_CARD", card.getId().toString(), "Initial ATM PIN configured", "SUCCESS");
    }

    @Override
    @Transactional
    public void changePin(Long userId, ChangePinRequest request) {
        AtmCard card = getCardForUser(userId);
        verifyPin(card, request.currentPin());
        if (request.currentPin().equals(request.newPin())) {
            throw new BadRequestException("SAME_PIN", "New PIN must be different from current PIN");
        }
        card.setPinHash(passwordEncoder.encode(request.newPin()));
        card.setPinSet(true);
        atmCardRepository.save(card);

        User user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            notificationService.notify(user, "ATM PIN Changed",
                    "Your ATM transaction PIN was updated successfully.", NotificationCategory.SECURITY);
            auditLogService.log(userId, user.getUsername(), user.getRole().name(),
                    "CHANGE_ATM_PIN", "ATM_CARD", card.getId().toString(), "ATM PIN updated", "SUCCESS");
        }
    }

    @Override
    public void verifyPin(AtmCard card, String rawPin) {
        if (!card.isPinSet() || card.getPinHash() == null) {
            throw new BadRequestException("PIN_NOT_SET", "ATM PIN has not been set yet. Please set your PIN first.");
        }
        if (card.getPinLockedUntil() != null && card.getPinLockedUntil().isAfter(LocalDateTime.now())) {
            throw new PinLockedException("ATM PIN is temporarily locked due to multiple failed attempts. Try again after "
                    + card.getPinLockedUntil());
        }
        if (card.getPinLockedUntil() != null && card.getPinLockedUntil().isBefore(LocalDateTime.now())) {
            pinAttemptTracker.resetAttempts(card.getId());
        } else if (card.getCardStatus() == CardStatus.BLOCKED) {
            throw new PinLockedException("ATM Card is blocked. Please contact support.");
        }

        if (!passwordEncoder.matches(rawPin, card.getPinHash())) {
            int remaining = pinAttemptTracker.recordFailedAttempt(card.getId());
            auditLogService.log(null, card.getCardHolderName(), "CUSTOMER",
                    "PIN_VERIFICATION_FAILED", "ATM_CARD", card.getId().toString(),
                    "Invalid PIN attempt. Remaining attempts: " + remaining, "FAILED");
            if (remaining <= 0) {
                throw new PinLockedException("Maximum PIN attempts exceeded. Card locked for 15 minutes.");
            }
            throw new InvalidPinException("Incorrect ATM PIN. " + remaining + " attempt(s) remaining.");
        }

        pinAttemptTracker.resetAttempts(card.getId());
    }

    @Override
    public void recordFailedPinAttempt(Long cardId) {
        pinAttemptTracker.recordFailedAttempt(cardId);
    }

    @Override
    public void resetPinAttempts(Long cardId) {
        pinAttemptTracker.resetAttempts(cardId);
    }

    private AtmCard getCardForUser(Long userId) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        Account account = accountRepository.findFirstByCustomerIdOrderByIdAsc(customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        return atmCardRepository.findByAccountId(account.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ATM card not found"));
    }
}
