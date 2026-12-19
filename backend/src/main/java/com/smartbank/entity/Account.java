package com.smartbank.entity;

import com.smartbank.enums.AccountStatus;
import com.smartbank.enums.AccountType;
import com.smartbank.exception.AccountInactiveException;
import com.smartbank.exception.BadRequestException;
import com.smartbank.exception.LimitExceededException;
import com.smartbank.service.AccountOperations;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class for all SmartBank bank accounts.
 * Demonstrates Abstraction, Encapsulation (protected balance with validated mutations),
 * SINGLE_TABLE Inheritance, Template Method validation, and Method Overloading.
 */
@Entity
@Table(name = "bank_accounts", indexes = {
        @Index(name = "idx_accounts_number", columnList = "account_number"),
        @Index(name = "idx_accounts_customer", columnList = "customer_id")
})
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "account_type", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class Account extends BaseEntity implements AccountOperations {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_type_id")
    private AccountTypeConfig accountTypeConfig;

    @Column(name = "account_number", nullable = false, unique = true, length = 20)
    private String accountNumber;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(nullable = false, length = 10)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(name = "daily_withdrawal_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal dailyWithdrawalLimit = new BigDecimal("50000.00");

    @Column(name = "daily_transfer_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal dailyTransferLimit = new BigDecimal("200000.00");

    @Column(name = "minimum_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal minimumBalance = BigDecimal.ZERO;

    @Column(name = "interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRate = BigDecimal.ZERO;

    @Column(name = "overdraft_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal overdraftLimit = BigDecimal.ZERO;

    @Column(name = "employer_name", length = 120)
    private String employerName;

    @Column(name = "ifsc_code", nullable = false, length = 20)
    private String ifscCode = "SMRT0001001";

    @Column(name = "branch_name", nullable = false, length = 100)
    private String branchName = "SmartBank Digital Main Branch";

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @OneToMany(mappedBy = "account", fetch = FetchType.LAZY)
    private List<Transaction> transactions = new ArrayList<>();

    protected Account() {
    }

    protected Account(Customer customer, String accountNumber, BigDecimal openingBalance) {
        this.customer = customer;
        this.accountNumber = accountNumber;
        if (openingBalance != null) {
            if (openingBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("INVALID_OPENING_BALANCE", "Opening deposit cannot be negative");
            }
            this.balance = openingBalance.setScale(2, RoundingMode.HALF_UP);
        }
    }

    @Override
    public void deposit(BigDecimal amount) {
        ensureActive("Account is not active for deposits");
        BigDecimal validAmount = requirePositiveAmount(amount);
        this.balance = this.balance.add(validAmount);
    }

    @Override
    public void withdraw(BigDecimal amount) {
        withdraw(amount, BigDecimal.ZERO);
    }

    @Override
    public void withdraw(BigDecimal amount, BigDecimal alreadyWithdrawnToday) {
        ensureActive("Account is not active for withdrawals");
        BigDecimal validAmount = requirePositiveAmount(amount);
        BigDecimal usedToday = alreadyWithdrawnToday != null ? alreadyWithdrawnToday : BigDecimal.ZERO;
        if (usedToday.add(validAmount).compareTo(dailyWithdrawalLimit) > 0) {
            throw new LimitExceededException("Daily withdrawal limit of INR " + dailyWithdrawalLimit
                    + " exceeded. Already used today: INR " + usedToday);
        }
        validateWithdrawal(validAmount, usedToday);
        this.balance = this.balance.subtract(validAmount);
    }

    public void transferDebit(BigDecimal amount, BigDecimal alreadyTransferredToday) {
        ensureActive("Your account is not active for transfers");
        BigDecimal validAmount = requirePositiveAmount(amount);
        BigDecimal usedToday = alreadyTransferredToday != null ? alreadyTransferredToday : BigDecimal.ZERO;
        if (usedToday.add(validAmount).compareTo(dailyTransferLimit) > 0) {
            throw new LimitExceededException("Daily transfer limit of INR " + dailyTransferLimit
                    + " exceeded. Already used today: INR " + usedToday);
        }
        validateWithdrawal(validAmount, BigDecimal.ZERO);
        this.balance = this.balance.subtract(validAmount);
    }

    public void transferCredit(BigDecimal amount) {
        ensureActive("Beneficiary account is inactive or frozen");
        BigDecimal validAmount = requirePositiveAmount(amount);
        this.balance = this.balance.add(validAmount);
    }

    @Override
    public BigDecimal calculateInterest() {
        return calculateInterest(12);
    }

    @Override
    public BigDecimal calculateInterest(int months) {
        return calculateInterest(months, getStandardInterestRate());
    }

    @Override
    public BigDecimal calculateInterest(int months, BigDecimal customAnnualRate) {
        if (months <= 0) {
            throw new BadRequestException("INVALID_TERM", "Interest period in months must be greater than zero");
        }
        if (customAnnualRate == null || customAnnualRate.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_RATE", "Interest rate cannot be negative");
        }
        if (this.balance.compareTo(BigDecimal.ZERO) <= 0 || customAnnualRate.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return this.balance
                .multiply(customAnnualRate)
                .multiply(BigDecimal.valueOf(months))
                .divide(BigDecimal.valueOf(1200), 2, RoundingMode.HALF_UP);
    }

    protected void ensureActive(String message) {
        if (this.status != AccountStatus.ACTIVE) {
            throw new AccountInactiveException(message + " (status: " + this.status + ")");
        }
    }

    protected BigDecimal requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("INVALID_AMOUNT", "Transaction amount must be greater than zero");
        }
        return amount;
    }

    public abstract BigDecimal getStandardInterestRate();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }

    public AccountTypeConfig getAccountTypeConfig() { return accountTypeConfig; }
    public void setAccountTypeConfig(AccountTypeConfig accountTypeConfig) { this.accountTypeConfig = accountTypeConfig; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public BigDecimal getBalance() { return balance; }

    // Protected setter preserves encapsulation while allowing JPA & subclasses controlled access
    protected void setBalance(BigDecimal balance) {
        if (balance == null) {
            throw new IllegalArgumentException("Balance cannot be null");
        }
        this.balance = balance;
    }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) { this.status = status; }

    public BigDecimal getDailyWithdrawalLimit() { return dailyWithdrawalLimit; }
    public void setDailyWithdrawalLimit(BigDecimal dailyWithdrawalLimit) { this.dailyWithdrawalLimit = dailyWithdrawalLimit; }

    public BigDecimal getDailyTransferLimit() { return dailyTransferLimit; }
    public void setDailyTransferLimit(BigDecimal dailyTransferLimit) { this.dailyTransferLimit = dailyTransferLimit; }

    public BigDecimal getMinimumBalance() { return minimumBalance; }
    public void setMinimumBalance(BigDecimal minimumBalance) { this.minimumBalance = minimumBalance; }

    public BigDecimal getInterestRate() { return interestRate; }
    public void setInterestRate(BigDecimal interestRate) { this.interestRate = interestRate; }

    public BigDecimal getOverdraftLimit() { return overdraftLimit; }
    public void setOverdraftLimit(BigDecimal overdraftLimit) { this.overdraftLimit = overdraftLimit; }

    public String getEmployerName() { return employerName; }
    public void setEmployerName(String employerName) { this.employerName = employerName; }

    public String getIfscCode() { return ifscCode; }
    public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }

    public String getBranchName() { return branchName; }
    public void setBranchName(String branchName) { this.branchName = branchName; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }
}
