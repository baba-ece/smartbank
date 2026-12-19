package com.smartbank.repository;

import com.smartbank.entity.AccountTypeConfig;
import com.smartbank.enums.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AccountTypeConfigRepository extends JpaRepository<AccountTypeConfig, Long> {
    Optional<AccountTypeConfig> findByCode(AccountType code);
}
