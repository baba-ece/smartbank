package com.smartbank.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a persisted transaction receipt owned via Composition by Transaction.
 * A TransactionReceipt cannot exist independently of its parent Transaction.
 */
@Entity
@Table(name = "transaction_receipts")
public class TransactionReceipt extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false, unique = true)
    private Transaction transaction;

    @Column(name = "receipt_number", nullable = false, unique = true, length = 50)
    private String receiptNumber;

    @Column(name = "terminal_id", nullable = false, length = 40)
    private String terminalId;

    @Column(name = "masked_account_number", nullable = false, length = 30)
    private String maskedAccountNumber;

    @Column(name = "account_type", nullable = false, length = 20)
    private String accountType;

    @Column(name = "transaction_type", nullable = false, length = 30)
    private String transactionType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "receipt_summary", nullable = false, length = 400)
    private String receiptSummary;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    protected TransactionReceipt() {
    }

    public TransactionReceipt(
            Transaction transaction,
            String receiptNumber,
            String terminalId,
            String maskedAccountNumber,
            String accountType,
            String transactionType,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String status,
            String receiptSummary,
            LocalDateTime issuedAt) {
        this.transaction = transaction;
        this.receiptNumber = receiptNumber;
        this.terminalId = terminalId;
        this.maskedAccountNumber = maskedAccountNumber;
        this.accountType = accountType;
        this.transactionType = transactionType;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.status = status;
        this.receiptSummary = receiptSummary;
        this.issuedAt = issuedAt;
    }

    public Long getId() { return id; }
    public Transaction getTransaction() { return transaction; }
    public String getReceiptNumber() { return receiptNumber; }
    public String getTerminalId() { return terminalId; }
    public String getMaskedAccountNumber() { return maskedAccountNumber; }
    public String getAccountType() { return accountType; }
    public String getTransactionType() { return transactionType; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getStatus() { return status; }
    public String getReceiptSummary() { return receiptSummary; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
}
