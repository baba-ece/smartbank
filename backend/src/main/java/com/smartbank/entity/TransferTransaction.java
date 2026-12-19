package com.smartbank.entity;

import com.smartbank.enums.TransactionDirection;
import com.smartbank.enums.TransactionStatus;
import com.smartbank.enums.TransactionType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Concrete Transaction subclass representing atomic inter-account fund transfers.
 */
@Entity
@DiscriminatorValue("TRANSFER")
public class TransferTransaction extends Transaction {

    public TransferTransaction() {
    }

    public static TransferTransaction outgoing(TransactionType type) {
        TransferTransaction txn = new TransferTransaction();
        txn.setTransactionType(type != null ? type : TransactionType.TRANSFER_OUT);
        txn.setDirection(TransactionDirection.DEBIT);
        return txn;
    }

    public static TransferTransaction incoming() {
        TransferTransaction txn = new TransferTransaction();
        txn.setTransactionType(TransactionType.TRANSFER_IN);
        txn.setDirection(TransactionDirection.CREDIT);
        return txn;
    }

    @Override
    public String getReceiptHeader() {
        if (getStatus() == TransactionStatus.FAILED) {
            return "SMARTBANK FAILED TRANSFER NOTICE";
        }
        return getDirection() == TransactionDirection.DEBIT
                ? "SMARTBANK FUND TRANSFER DEBIT RECEIPT"
                : "SMARTBANK FUND TRANSFER CREDIT ADVICE";
    }

    @Override
    public boolean isDebitOperation() {
        return getDirection() == TransactionDirection.DEBIT;
    }
}
