package com.smartbank.entity;

import com.smartbank.enums.TransactionDirection;
import com.smartbank.enums.TransactionStatus;
import com.smartbank.enums.TransactionType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Concrete Transaction subclass representing ATM or portal cash withdrawal operations.
 */
@Entity
@DiscriminatorValue("WITHDRAWAL")
public class WithdrawalTransaction extends Transaction {

    public WithdrawalTransaction() {
        setTransactionType(TransactionType.WITHDRAWAL);
        setDirection(TransactionDirection.DEBIT);
    }

    @Override
    public String getReceiptHeader() {
        return getStatus() == TransactionStatus.FAILED
                ? "SMARTBANK DECLINED WITHDRAWAL SLIP"
                : "SMARTBANK ATM CASH WITHDRAWAL RECEIPT";
    }

    @Override
    public boolean isDebitOperation() {
        return true;
    }
}
