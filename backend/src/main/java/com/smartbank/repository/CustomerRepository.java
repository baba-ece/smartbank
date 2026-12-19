package com.smartbank.repository;

import com.smartbank.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query("SELECT c FROM Customer c WHERE c.id = :userId")
    Optional<Customer> findByUserId(@Param("userId") Long userId);

    Optional<Customer> findByCustomerId(String customerId);

    boolean existsByCustomerId(String customerId);

    @Query("SELECT DISTINCT c FROM Customer c LEFT JOIN Account a ON a.customer = c " +
           "WHERE (:query IS NULL OR :query = '' " +
           "OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(c.customerId) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR a.accountNumber LIKE CONCAT('%', :query, '%'))")
    Page<Customer> searchCustomers(@Param("query") String query, Pageable pageable);
}
