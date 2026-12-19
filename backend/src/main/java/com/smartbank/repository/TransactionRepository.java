package com.smartbank.repository;

import com.smartbank.entity.Transaction;
import com.smartbank.enums.TransactionStatus;
import com.smartbank.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByTransactionRef(String transactionRef);
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);
    List<Transaction> findTop10ByAccountIdOrderByCreatedAtDescIdDesc(Long accountId);
    Page<Transaction> findByAccountIdOrderByCreatedAtDescIdDesc(Long accountId, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.account.id = :accountId " +
           "AND (:type IS NULL OR t.transactionType = :type) " +
           "AND (:txnRef IS NULL OR :txnRef = '' OR LOWER(t.transactionRef) LIKE LOWER(CONCAT('%', :txnRef, '%'))) " +
           "AND (:startDate IS NULL OR t.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR t.createdAt <= :endDate) " +
           "ORDER BY t.createdAt DESC, t.id DESC")
    Page<Transaction> filterAccountTransactions(
            @Param("accountId") Long accountId,
            @Param("type") TransactionType type,
            @Param("txnRef") String txnRef,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.account.id = :accountId " +
           "AND (:type IS NULL OR t.transactionType = :type) " +
           "AND (:txnRef IS NULL OR :txnRef = '' OR LOWER(t.transactionRef) LIKE LOWER(CONCAT('%', :txnRef, '%'))) " +
           "AND (:startDate IS NULL OR t.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR t.createdAt <= :endDate) " +
           "ORDER BY t.createdAt DESC, t.id DESC")
    List<Transaction> findAllForExport(
            @Param("accountId") Long accountId,
            @Param("type") TransactionType type,
            @Param("txnRef") String txnRef,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.account.id = :accountId AND t.transactionType = :type " +
           "AND t.status = com.smartbank.enums.TransactionStatus.SUCCESS " +
           "AND t.createdAt >= :since")
    BigDecimal sumAmountByAccountAndTypeSince(
            @Param("accountId") Long accountId,
            @Param("type") TransactionType type,
            @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.account.id = :accountId " +
           "AND t.direction = com.smartbank.enums.TransactionDirection.DEBIT " +
           "AND t.status = com.smartbank.enums.TransactionStatus.SUCCESS " +
           "AND t.createdAt >= :since")
    long countRecentDebits(@Param("accountId") Long accountId, @Param("since") LocalDateTime since);

    @Query("SELECT t FROM Transaction t JOIN FETCH t.account a " +
           "WHERE (:suspiciousOnly = false OR t.flaggedSuspicious = true) " +
           "AND (:type IS NULL OR t.transactionType = :type) " +
           "AND (:status IS NULL OR t.status = :status) " +
           "AND (:query IS NULL OR :query = '' " +
           "OR LOWER(t.transactionRef) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR a.accountNumber LIKE CONCAT('%', :query, '%')) " +
           "ORDER BY t.createdAt DESC, t.id DESC")
    Page<Transaction> searchAllTransactions(
            @Param("suspiciousOnly") boolean suspiciousOnly,
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status,
            @Param("query") String query,
            Pageable pageable);

    long countByFlaggedSuspiciousTrue();

    long countByStatus(TransactionStatus status);

    List<Transaction> findByAccountIdAndCreatedAtAfterOrderByCreatedAtAsc(Long accountId, LocalDateTime after);
}
