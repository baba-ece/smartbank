package com.smartbank.entity;

import com.smartbank.enums.AccountType;
import com.smartbank.exception.BadRequestException;

import java.math.BigDecimal;

/**
 * Factory creating the concrete polymorphic Account subclass for a requested AccountType.
 */
public final class AccountFactory {

    private AccountFactory() {
    }

    public static Account createAccount(
            AccountType accountType,
            Customer customer,
            String accountNumber,
            BigDecimal openingBalance,
            String employerName,
            AccountTypeConfig config) {
        if (accountType == null) {
            throw new BadRequestException("INVALID_ACCOUNT_TYPE", "Account type is required");
        }
        Account account = switch (accountType) {
            case SAVINGS -> new SavingsAccount(customer, accountNumber, openingBalance);
            case CURRENT -> new CurrentAccount(customer, accountNumber, openingBalance);
            case SALARY -> new SalaryAccount(customer, accountNumber, openingBalance, employerName);
        };
        if (config != null) {
            account.setAccountTypeConfig(config);
            account.setMinimumBalance(config.getMinimumBalance());
            account.setInterestRate(config.getAnnualInterestRate());
            account.setDailyWithdrawalLimit(config.getDefaultDailyWithdrawalLimit());
            account.setDailyTransferLimit(config.getDefaultDailyTransferLimit());
            account.setOverdraftLimit(config.getOverdraftLimit());
        }
        return account;
    }
}
