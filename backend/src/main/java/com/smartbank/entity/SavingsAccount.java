package com.smartbank.entity;

import com.smartbank.enums.AccountType;
import com.smartbank.exception.InsufficientBalanceException;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;

/**
 * SavingsAccount enforces a INR 1,000 minimum balance requirement and earns 4.00% p.a. interest.
 * Demonstrates Inheritance and Polymorphic Method Overriding.
 */
@Entity
@DiscriminatorValue("SAVINGS")
public class SavingsAccount extends Account {

    public static final BigDecimal DEFAULT_MIN_BALANCE = new BigDecimal("1000.00");
    public static final BigDecimal DEFAULT_INTEREST_RATE = new BigDecimal("4.00");
    public static final BigDecimal DEFAULT_WITHDRAWAL_LIMIT = new BigDecimal("50000.00");
    public static final BigDecimal DEFAULT_TRANSFER_LIMIT = new BigDecimal("200000.00");

    public SavingsAccount() {
        applySavingsDefaults();
    }

    public SavingsAccount(Customer customer, String accountNumber, BigDecimal openingBalance) {
        super(customer, accountNumber, openingBalance);
        applySavingsDefaults();
    }

    private void applySavingsDefaults() {
        setMinimumBalance(DEFAULT_MIN_BALANCE);
        setInterestRate(DEFAULT_INTEREST_RATE);
        setDailyWithdrawalLimit(DEFAULT_WITHDRAWAL_LIMIT);
        setDailyTransferLimit(DEFAULT_TRANSFER_LIMIT);
        setOverdraftLimit(BigDecimal.ZERO);
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.SAVINGS;
    }

    @Override
    public BigDecimal getMinimumBalanceRequired() {
        return getMinimumBalance() != null ? getMinimumBalance() : DEFAULT_MIN_BALANCE;
    }

    @Override
    public BigDecimal getStandardInterestRate() {
        return getInterestRate() != null && getInterestRate().compareTo(BigDecimal.ZERO) > 0
                ? getInterestRate() : DEFAULT_INTEREST_RATE;
    }

    @Override
    public BigDecimal getAvailableWithdrawalFunds() {
        BigDecimal usable = getBalance().subtract(getMinimumBalanceRequired());
        return usable.compareTo(BigDecimal.ZERO) > 0 ? usable : BigDecimal.ZERO;
    }

    @Override
    public void validateWithdrawal(BigDecimal amount, BigDecimal alreadyWithdrawnToday) {
        BigDecimal minBal = getMinimumBalanceRequired();
        BigDecimal projected = getBalance().subtract(amount);
        if (projected.compareTo(BigDecimal.ZERO) < 0) {
            throw new InsufficientBalanceException("Insufficient balance. Available: INR " + getBalance());
        }
        if (projected.compareTo(minBal) < 0) {
            throw new InsufficientBalanceException("Savings Account requires maintaining a minimum balance of INR "
                    + minBal + ". Available withdrawable funds: INR " + getAvailableWithdrawalFunds());
        }
    }

    @Override
    public String getAccountPolicySummary() {
        return "Savings Account: Min Balance INR " + getMinimumBalanceRequired()
                + " | Interest " + getStandardInterestRate() + "% p.a. | Daily ATM Limit INR " + getDailyWithdrawalLimit();
    }
}
