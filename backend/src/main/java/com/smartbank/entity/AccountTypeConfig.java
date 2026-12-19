package com.smartbank.entity;

import com.smartbank.enums.AccountType;
import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Normalized account_types lookup/configuration table storing policy rules
 * for Savings, Current, and Salary accounts.
 */
@Entity
@Table(name = "account_types")
public class AccountTypeConfig extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 20)
    private AccountType code;

    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Column(name = "minimum_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal minimumBalance;

    @Column(name = "annual_interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualInterestRate;

    @Column(name = "default_daily_withdrawal_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal defaultDailyWithdrawalLimit;

    @Column(name = "default_daily_transfer_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal defaultDailyTransferLimit;

    @Column(name = "overdraft_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal overdraftLimit;

    @Column(nullable = false, length = 300)
    private String description;

    protected AccountTypeConfig() {
    }

    public AccountTypeConfig(
            AccountType code,
            String displayName,
            BigDecimal minimumBalance,
            BigDecimal annualInterestRate,
            BigDecimal defaultDailyWithdrawalLimit,
            BigDecimal defaultDailyTransferLimit,
            BigDecimal overdraftLimit,
            String description) {
        this.code = code;
        this.displayName = displayName;
        this.minimumBalance = minimumBalance;
        this.annualInterestRate = annualInterestRate;
        this.defaultDailyWithdrawalLimit = defaultDailyWithdrawalLimit;
        this.defaultDailyTransferLimit = defaultDailyTransferLimit;
        this.overdraftLimit = overdraftLimit;
        this.description = description;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public AccountType getCode() { return code; }
    public void setCode(AccountType code) { this.code = code; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public BigDecimal getMinimumBalance() { return minimumBalance; }
    public void setMinimumBalance(BigDecimal minimumBalance) { this.minimumBalance = minimumBalance; }

    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public void setAnnualInterestRate(BigDecimal annualInterestRate) { this.annualInterestRate = annualInterestRate; }

    public BigDecimal getDefaultDailyWithdrawalLimit() { return defaultDailyWithdrawalLimit; }
    public void setDefaultDailyWithdrawalLimit(BigDecimal defaultDailyWithdrawalLimit) { this.defaultDailyWithdrawalLimit = defaultDailyWithdrawalLimit; }

    public BigDecimal getDefaultDailyTransferLimit() { return defaultDailyTransferLimit; }
    public void setDefaultDailyTransferLimit(BigDecimal defaultDailyTransferLimit) { this.defaultDailyTransferLimit = defaultDailyTransferLimit; }

    public BigDecimal getOverdraftLimit() { return overdraftLimit; }
    public void setOverdraftLimit(BigDecimal overdraftLimit) { this.overdraftLimit = overdraftLimit; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
