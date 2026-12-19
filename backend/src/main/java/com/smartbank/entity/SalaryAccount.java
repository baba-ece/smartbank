package com.smartbank.entity;

import com.smartbank.enums.AccountType;
import com.smartbank.exception.InsufficientBalanceException;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;

/**
 * SalaryAccount provides zero-balance privilege (INR 0 minimum balance),
 * 3.50% p.a. interest, and elevated daily withdrawal limits.
 */
@Entity
@DiscriminatorValue("SALARY")
public class SalaryAccount extends Account {

    public static final BigDecimal DEFAULT_INTEREST_RATE = new BigDecimal("3.50");
    public static final BigDecimal DEFAULT_WITHDRAWAL_LIMIT = new BigDecimal("75000.00");
    public static final BigDecimal DEFAULT_TRANSFER_LIMIT = new BigDecimal("300000.00");

    public SalaryAccount() {
        applySalaryDefaults();
    }

    public SalaryAccount(Customer customer, String accountNumber, BigDecimal openingBalance, String employerName) {
        super(customer, accountNumber, openingBalance);
        setEmployerName(employerName != null && !employerName.isBlank() ? employerName.trim() : "Registered Corporate Employer");
        applySalaryDefaults();
    }

    private void applySalaryDefaults() {
        setMinimumBalance(BigDecimal.ZERO);
        setInterestRate(DEFAULT_INTEREST_RATE);
        setDailyWithdrawalLimit(DEFAULT_WITHDRAWAL_LIMIT);
        setDailyTransferLimit(DEFAULT_TRANSFER_LIMIT);
        setOverdraftLimit(BigDecimal.ZERO);
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.SALARY;
    }

    @Override
    public BigDecimal getMinimumBalanceRequired() {
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal getStandardInterestRate() {
        return getInterestRate() != null && getInterestRate().compareTo(BigDecimal.ZERO) > 0
                ? getInterestRate() : DEFAULT_INTEREST_RATE;
    }

    @Override
    public BigDecimal getAvailableWithdrawalFunds() {
        return getBalance().compareTo(BigDecimal.ZERO) > 0 ? getBalance() : BigDecimal.ZERO;
    }

    @Override
    public void validateWithdrawal(BigDecimal amount, BigDecimal alreadyWithdrawnToday) {
        if (getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance in Salary Account. Available: INR " + getBalance());
        }
    }

    @Override
    public String getAccountPolicySummary() {
        return "Salary Account (Zero-Balance Privilege): Min Balance INR 0.00 | Interest "
                + getStandardInterestRate() + "% p.a. | Daily ATM Limit INR " + getDailyWithdrawalLimit();
    }
}
