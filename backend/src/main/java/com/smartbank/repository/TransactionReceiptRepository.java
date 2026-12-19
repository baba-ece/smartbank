package com.smartbank.repository;

import com.smartbank.entity.TransactionReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TransactionReceiptRepository extends JpaRepository<TransactionReceipt, Long> {
    Optional<TransactionReceipt> findByReceiptNumber(String receiptNumber);
    Optional<TransactionReceipt> findByTransactionId(Long transactionId);
}
