package com.smartbank.repository;

import com.smartbank.entity.BankEmployee;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BankEmployeeRepository extends JpaRepository<BankEmployee, Long> {
    Optional<BankEmployee> findByEmployeeId(String employeeId);
    boolean existsByEmployeeId(String employeeId);
}
