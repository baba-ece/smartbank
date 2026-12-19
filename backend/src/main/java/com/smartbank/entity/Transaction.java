package com.smartbank.entity;

import com.smartbank.enums.TransactionChannel;
import com.smartbank.enums.TransactionDirection;
import com.smartbank.enums.TransactionStatus;
import com.smartbank.enums.TransactionType;
import com.smartbank.util.BankingUtils;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Abstract base entity representing a financial transaction.
 * Demonstrates Abstraction, Inheritance (DepositTransaction, WithdrawalTransaction, TransferTransaction),
 * and Composition with TransactionReceipt.
 */
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_txn_ref", columnList = "transaction_ref"),
        @Index(name = "idx_txn_account_created", columnList = "account_id, created_at"),
        @Index(name = "idx_txn_type", columnList = "transaction_type"),
        @Index(name = "idx_txn_suspicious", columnList = "flagged_suspicious"),
        @Index(name = "idx_txn_status", columnList = "status")
})
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "txn_kind", discriminatorType = DiscriminatorType.STRING, length = 30)
public abstract class Transaction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_ref", nullable = false, unique = true, length = 40)
    private String transactionRef;

    @Column(name = "idempotency_key", unique = true, length = 80)
    private String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "counterparty_account_number", length = 20)
    private String counterpartyAccountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 30)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransactionDirection direction;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(length = 255)
    private String remarks;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionChannel channel = TransactionChannel.WEB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status = TransactionStatus.SUCCESS;

    @Column(name = "flagged_suspicious", nullable = false)
    private boolean flaggedSuspicious = false;

    @OneToOne(mappedBy = "transaction", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private TransactionReceipt receipt;

    protected Transaction() {
    }

    public abstract String getReceiptHeader();

    public abstract boolean isDebitOperation();

    public TransactionReceipt generateReceipt(String terminalId) {
        String resolvedTerminal = (terminalId != null && !terminalId.isBlank())
                ? terminalId
                : (channel == TransactionChannel.ATM ? "ATM-KIOSK-01" : "WEB-PORTAL");
        String acctMasked = account != null ? BankingUtils.maskAccountNumber(account.getAccountNumber()) : "XXXX";
        String acctType = account != null ? account.getAccountType().name() : "UNKNOWN";
        String summary = String.format("%s | Ref: %s | Acct: %s (%s) | Amt: INR %s | Bal: INR %s | Status: %s",
                getReceiptHeader(),
                transactionRef,
                acctMasked,
                acctType,
                amount,
                balanceAfter,
                status);
        TransactionReceipt created = new TransactionReceipt(
                this,
                "RCPT-" + transactionRef,
                resolvedTerminal,
                acctMasked,
                acctType,
                transactionType.name(),
                amount,
                balanceAfter,
                status.name(),
                summary,
                LocalDateTime.now()
        );
        this.receipt = created;
        return created;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTransactionRef() { return transactionRef; }
    public void setTransactionRef(String transactionRef) { this.transactionRef = transactionRef; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public Account getAccount() { return account; }
    public void setAccount(Account account) { this.account = account; }

    public String getCounterpartyAccountNumber() { return counterpartyAccountNumber; }
    public void setCounterpartyAccountNumber(String counterpartyAccountNumber) { this.counterpartyAccountNumber = counterpartyAccountNumber; }

    public TransactionType getTransactionType() { return transactionType; }
    public void setTransactionType(TransactionType transactionType) { this.transactionType = transactionType; }

    public TransactionDirection getDirection() { return direction; }
    public void setDirection(TransactionDirection direction) { this.direction = direction; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(BigDecimal balanceAfter) { this.balanceAfter = balanceAfter; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public TransactionChannel getChannel() { return channel; }
    public void setChannel(TransactionChannel channel) { this.channel = channel; }

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }

    public boolean isFlaggedSuspicious() { return flaggedSuspicious; }
    public void setFlaggedSuspicious(boolean flaggedSuspicious) { this.flaggedSuspicious = flaggedSuspicious; }

    public TransactionReceipt getReceipt() { return receipt; }
    public void setReceipt(TransactionReceipt receipt) { this.receipt = receipt; }
}
