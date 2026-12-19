package com.smartbank.entity;

import com.smartbank.enums.TransactionDirection;
import com.smartbank.enums.TransactionType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Concrete Transaction subclass representing cash deposit operations.
 */
@Entity
@DiscriminatorValue("DEPOSIT")
public class DepositTransaction extends Transaction {

    public DepositTransaction() {
        setTransactionType(TransactionType.DEPOSIT);
        setDirection(TransactionDirection.CREDIT);
    }

    @Override
    public String getReceiptHeader() {
        return "SMARTBANK CASH DEPOSIT RECEIPT";
    }

    @Override
    public boolean isDebitOperation() {
        return false;
    }
}
