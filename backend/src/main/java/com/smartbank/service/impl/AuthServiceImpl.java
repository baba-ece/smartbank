package com.smartbank.service.impl;

import com.smartbank.dto.auth.*;
import com.smartbank.entity.*;
import com.smartbank.enums.*;
import com.smartbank.exception.BadRequestException;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.*;
import com.smartbank.security.AuthenticatedUser;
import com.smartbank.security.JwtService;
import com.smartbank.security.TokenBlacklistService;
import com.smartbank.service.AuditLogService;
import com.smartbank.service.AuthService;
import com.smartbank.service.NotificationService;
import com.smartbank.util.BankingUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final AccountTypeConfigRepository accountTypeConfigRepository;
    private final BankRepository bankRepository;
    private final AtmCardRepository atmCardRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public AuthServiceImpl(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            AccountTypeConfigRepository accountTypeConfigRepository,
            BankRepository bankRepository,
            AtmCardRepository atmCardRepository,
            TransactionRepository transactionRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenBlacklistService tokenBlacklistService,
            NotificationService notificationService,
            AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.accountTypeConfigRepository = accountTypeConfigRepository;
        this.bankRepository = bankRepository;
        this.atmCardRepository = atmCardRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new BadRequestException("EMAIL_EXISTS", "An account with this email already exists");
        }

        String customerId = generateUniqueCustomerId();
        String accountNumber = generateUniqueAccountNumber();
        String cardNumber = generateUniqueCardNumber();

        Customer customer = new Customer();
        customer.setUsername(customerId);
        customer.setEmail(request.email().trim().toLowerCase());
        customer.setPasswordHash(passwordEncoder.encode(request.password()));
        customer.setFullName(request.fullName().trim());
        customer.setRole(Role.CUSTOMER);
        customer.setEnabled(true);
        customer.setCustomerId(customerId);
        customer.setPhone(request.phone().trim());
        customer.setAddress(request.address().trim());
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setPanNumber(request.panNumber() != null && !request.panNumber().isBlank()
                ? request.panNumber().trim().toUpperCase() : null);
        customer.setKycStatus("VERIFIED");
        bankRepository.findByBankCode("SMARTBANK").ifPresent(customer::setBank);
        customer = customerRepository.save(customer);

        BigDecimal initialDeposit = request.initialDeposit() != null ? request.initialDeposit() : BigDecimal.ZERO;
        AccountTypeConfig config = accountTypeConfigRepository.findByCode(request.accountType()).orElse(null);

        Account account = AccountFactory.createAccount(
                request.accountType(),
                customer,
                accountNumber,
                initialDeposit,
                null,
                config
        );
        account.setStatus(AccountStatus.ACTIVE);
        account = accountRepository.save(account);

        AtmCard card = new AtmCard();
        card.setAccount(account);
        card.setCardNumber(cardNumber);
        card.setCardHolderName(customer.getFullName().toUpperCase());
        card.setExpiryDate("12/31");
        if (request.atmPin() != null && !request.atmPin().isBlank()) {
            card.updateEncodedPin(passwordEncoder.encode(request.atmPin()));
        } else {
            card.setPinSet(false);
            card.setCardStatus(CardStatus.ACTIVE);
        }
        atmCardRepository.save(card);

        if (initialDeposit.compareTo(BigDecimal.ZERO) > 0) {
            DepositTransaction openingTxn = new DepositTransaction();
            openingTxn.setTransactionRef(BankingUtils.generateTransactionRef());
            openingTxn.setAccount(account);
            openingTxn.setAmount(initialDeposit);
            openingTxn.setBalanceAfter(account.getBalance());
            openingTxn.setRemarks("Opening Account Deposit");
            openingTxn.setChannel(TransactionChannel.WEB);
            openingTxn.setStatus(TransactionStatus.SUCCESS);
            openingTxn.generateReceipt("WEB-PORTAL");
            transactionRepository.save(openingTxn);
        }

        notificationService.notify(customer, "Welcome to SmartBank!",
                "Your " + request.accountType() + " account (" + BankingUtils.maskAccountNumber(accountNumber)
                        + ") is active. Customer ID: " + customerId, NotificationCategory.SYSTEM);
        auditLogService.log(customer.getId(), customerId, Role.CUSTOMER.name(),
                "CUSTOMER_REGISTERED", "BANK_ACCOUNT", accountNumber, "New customer account created", "SUCCESS");

        AuthenticatedUser authUser = new AuthenticatedUser(customer);
        String token = jwtService.generateToken(authUser);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMs(),
                Role.CUSTOMER.name(),
                customerId,
                customer.getFullName(),
                customer.getEmail(),
                accountNumber,
                card.isPinSet()
        );
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = resolveUserByIdentifier(request.identifier().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!user.isEnabled()) {
            throw new DisabledException("Your user account is disabled. Contact support.");
        }
        if (user.isTemporarilyLocked()) {
            throw new LockedException("Account is temporarily locked due to failed logins. Try again later.");
        }
        if (user.isLockExpired()) {
            user.resetLoginSecurityState();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.recordFailedLoginAttempt(5, 15);
            userRepository.save(user);
            auditLogService.log(user.getId(), user.getUsername(), user.getRole().name(),
                    "LOGIN_FAILED", "USER", user.getId().toString(), "Invalid password attempt #" + attempts, "FAILED");
            throw new BadCredentialsException("Invalid credentials");
        }

        user.resetLoginSecurityState();
        userRepository.save(user);

        AuthenticatedUser authUser = new AuthenticatedUser(user);
        String token = jwtService.generateToken(authUser);

        String customerId = user.getUsername();
        String fullName = user.getFullName() != null ? user.getFullName() : user.getUsername();
        String accountNumber = null;
        boolean pinSet = false;

        if (user.getRole() == Role.CUSTOMER) {
            Customer customer = customerRepository.findByUserId(user.getId()).orElse(null);
            if (customer != null) {
                customerId = customer.getCustomerId();
                fullName = customer.getFullName();
                Account account = accountRepository.findFirstByCustomerIdOrderByIdAsc(customer.getId()).orElse(null);
                if (account != null) {
                    accountNumber = account.getAccountNumber();
                    pinSet = atmCardRepository.findByAccountId(account.getId()).map(AtmCard::isPinSet).orElse(false);
                }
            }
        }

        auditLogService.log(user.getId(), user.getUsername(), user.getRole().name(),
                "LOGIN_SUCCESS", "USER", user.getId().toString(), "Authenticated via web portal", "SUCCESS");

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMs(),
                user.getRole().name(),
                customerId,
                fullName,
                user.getEmail(),
                accountNumber,
                pinSet
        );
    }

    @Override
    public void logout(String bearerToken, Long userId, String username, String role) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            String token = bearerToken.substring(7);
            tokenBlacklistService.revokeToken(token, jwtService.extractExpiration(token));
        }
        auditLogService.log(userId, username, role, "LOGOUT", "USER", String.valueOf(userId), "User logged out", "SUCCESS");
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("INVALID_PASSWORD", "Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BadRequestException("SAME_PASSWORD", "New password must be different from current password");
        }
        user.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        notificationService.notify(user, "Password Changed",
                "Your SmartBank login password was changed.", NotificationCategory.SECURITY);
        auditLogService.log(userId, user.getUsername(), user.getRole().name(),
                "CHANGE_PASSWORD", "USER", userId.toString(), "Login password updated", "SUCCESS");
    }

    @Override
    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        User user = resolveUserByIdentifier(request.identifier().trim())
                .orElseThrow(() -> new ResourceNotFoundException("No account found matching that identifier"));
        String resetToken = UUID.randomUUID().toString();
        user.issuePasswordResetToken(resetToken, 15);
        userRepository.save(user);
        auditLogService.log(user.getId(), user.getUsername(), user.getRole().name(),
                "FORGOT_PASSWORD_REQUEST", "USER", user.getId().toString(), "Password reset token issued", "SUCCESS");
        return new ForgotPasswordResponse(
                "Password reset token generated (valid for 15 minutes). Use it below to reset your password.",
                resetToken
        );
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(request.token().trim())
                .orElseThrow(() -> new BadRequestException("INVALID_TOKEN", "Invalid password reset token"));
        if (user.getPasswordResetExpiry() == null || user.getPasswordResetExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("EXPIRED_TOKEN", "Password reset token has expired");
        }
        user.completePasswordReset(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        notificationService.notify(user, "Password Reset Complete",
                "Your SmartBank password was reset successfully.", NotificationCategory.SECURITY);
        auditLogService.log(user.getId(), user.getUsername(), user.getRole().name(),
                "RESET_PASSWORD", "USER", user.getId().toString(), "Password reset via token", "SUCCESS");
    }

    private Optional<User> resolveUserByIdentifier(String identifier) {
        return userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(identifier.toLowerCase()))
                .or(() -> accountRepository.findByAccountNumber(identifier)
                        .map(acc -> (User) acc.getCustomer()));
    }

    private String generateUniqueCustomerId() {
        String id;
        do {
            id = "SB" + (100000 + Integer.parseInt(BankingUtils.generateDigits(6)) % 900000);
        } while (customerRepository.existsByCustomerId(id) || userRepository.existsByUsername(id));
        return id;
    }

    private String generateUniqueAccountNumber() {
        String num;
        do {
            num = "4011" + BankingUtils.generateDigits(8);
        } while (accountRepository.existsByAccountNumber(num));
        return num;
    }

    private String generateUniqueCardNumber() {
        String num;
        do {
            num = "4532" + BankingUtils.generateDigits(12);
        } while (atmCardRepository.existsByCardNumber(num));
        return num;
    }
}
