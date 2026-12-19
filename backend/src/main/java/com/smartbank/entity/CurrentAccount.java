package com.smartbank.entity;

import com.smartbank.enums.AccountType;
import com.smartbank.exception.InsufficientBalanceException;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * CurrentAccount is designed for business operations: higher daily limits,
 * an overdraft facility (INR 25,000), and 0.00% interest (overrides interest calculation).
 */
@Entity
@DiscriminatorValue("CURRENT")
public class CurrentAccount extends Account {

    public static final BigDecimal DEFAULT_OVERDRAFT_LIMIT = new BigDecimal("25000.00");
    public static final BigDecimal DEFAULT_WITHDRAWAL_LIMIT = new BigDecimal("100000.00");
    public static final BigDecimal DEFAULT_TRANSFER_LIMIT = new BigDecimal("500000.00");

    public CurrentAccount() {
        applyCurrentDefaults();
    }

    public CurrentAccount(Customer customer, String accountNumber, BigDecimal openingBalance) {
        super(customer, accountNumber, openingBalance);
        applyCurrentDefaults();
    }

    private void applyCurrentDefaults() {
        setMinimumBalance(BigDecimal.ZERO);
        setInterestRate(BigDecimal.ZERO);
        setDailyWithdrawalLimit(DEFAULT_WITHDRAWAL_LIMIT);
        setDailyTransferLimit(DEFAULT_TRANSFER_LIMIT);
        setOverdraftLimit(DEFAULT_OVERDRAFT_LIMIT);
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.CURRENT;
    }

    @Override
    public BigDecimal getMinimumBalanceRequired() {
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal getStandardInterestRate() {
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal getAvailableWithdrawalFunds() {
        BigDecimal od = getOverdraftLimit() != null ? getOverdraftLimit() : DEFAULT_OVERDRAFT_LIMIT;
        BigDecimal available = getBalance().add(od);
        return available.compareTo(BigDecimal.ZERO) > 0 ? available : BigDecimal.ZERO;
    }

    @Override
    public void validateWithdrawal(BigDecimal amount, BigDecimal alreadyWithdrawnToday) {
        BigDecimal od = getOverdraftLimit() != null ? getOverdraftLimit() : DEFAULT_OVERDRAFT_LIMIT;
        BigDecimal maxAllowed = getBalance().add(od);
        if (amount.compareTo(maxAllowed) > 0) {
            throw new InsufficientBalanceException("Insufficient balance and overdraft limit. Available with overdraft (INR "
                    + od + "): INR " + maxAllowed);
        }
    }

    @Override
    public BigDecimal calculateInterest(int months, BigDecimal customAnnualRate) {
        if (months <= 0) {
            throw new IllegalArgumentException("Months must be positive");
        }
        // Current accounts do not earn standard deposit interest
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getAccountPolicySummary() {
        return "Current Account: Overdraft Facility INR " + getOverdraftLimit()
                + " | 0% Interest | Daily ATM Limit INR " + getDailyWithdrawalLimit();
    }
}
