package com.smartbank.service;

import com.smartbank.enums.AccountType;
import java.math.BigDecimal;

/**
 * Defines core banking operations exposed by every account implementation.
 * Demonstrates Abstraction, Interface Segregation, Polymorphism, and Method Overloading.
 */
public interface AccountOperations {

    void deposit(BigDecimal amount);

    void withdraw(BigDecimal amount);

    void withdraw(BigDecimal amount, BigDecimal alreadyWithdrawnToday);

    void validateWithdrawal(BigDecimal amount, BigDecimal alreadyWithdrawnToday);

    BigDecimal calculateInterest();

    BigDecimal calculateInterest(int months);

    BigDecimal calculateInterest(int months, BigDecimal customAnnualRate);

    BigDecimal getMinimumBalanceRequired();

    BigDecimal getAvailableWithdrawalFunds();

    AccountType getAccountType();

    String getAccountPolicySummary();
}
