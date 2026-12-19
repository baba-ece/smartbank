-- SmartBank ATM & Digital Banking Simulation Database Schema (MySQL 8.0)
CREATE DATABASE IF NOT EXISTS smartbank_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE smartbank_db;

CREATE TABLE IF NOT EXISTS banks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bank_code VARCHAR(20) NOT NULL UNIQUE,
    bank_name VARCHAR(120) NOT NULL,
    ifsc_prefix VARCHAR(15) NOT NULL,
    headquarters_address VARCHAR(255) NOT NULL,
    support_email VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_type VARCHAR(20) NOT NULL,
    username VARCHAR(60) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    locked BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    lock_until DATETIME NULL,
    password_reset_token VARCHAR(120) NULL,
    password_reset_expiry DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_username (username),
    INDEX idx_users_email (email)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS customers (
    user_id BIGINT PRIMARY KEY,
    customer_id VARCHAR(20) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    address VARCHAR(255) NOT NULL,
    date_of_birth DATE NULL,
    pan_number VARCHAR(20) NULL,
    kyc_status VARCHAR(20) NOT NULL DEFAULT 'VERIFIED',
    bank_id BIGINT NULL,
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_customers_bank FOREIGN KEY (bank_id) REFERENCES banks(id),
    INDEX idx_customers_customer_id (customer_id),
    INDEX idx_customers_phone (phone)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS employees (
    user_id BIGINT PRIMARY KEY,
    employee_id VARCHAR(30) NOT NULL UNIQUE,
    department VARCHAR(80) NOT NULL,
    designation VARCHAR(80) NOT NULL,
    branch_code VARCHAR(20) NOT NULL DEFAULT 'SMRT0001001',
    hire_date DATE NULL,
    bank_id BIGINT NULL,
    CONSTRAINT fk_employees_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_employees_bank FOREIGN KEY (bank_id) REFERENCES banks(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS admin_users (
    user_id BIGINT PRIMARY KEY,
    admin_level VARCHAR(40) NOT NULL DEFAULT 'CHIEF_ADMIN',
    security_clearance VARCHAR(40) NOT NULL DEFAULT 'TIER_1',
    can_approve_high_value BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_admin_users_employee FOREIGN KEY (user_id) REFERENCES employees(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS account_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    display_name VARCHAR(80) NOT NULL,
    minimum_balance DECIMAL(19, 2) NOT NULL,
    annual_interest_rate DECIMAL(5, 2) NOT NULL,
    default_daily_withdrawal_limit DECIMAL(19, 2) NOT NULL,
    default_daily_transfer_limit DECIMAL(19, 2) NOT NULL,
    overdraft_limit DECIMAL(19, 2) NOT NULL,
    description VARCHAR(300) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bank_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_type VARCHAR(20) NOT NULL,
    customer_id BIGINT NOT NULL,
    account_type_id BIGINT NULL,
    account_number VARCHAR(20) NOT NULL UNIQUE,
    balance DECIMAL(19, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    daily_withdrawal_limit DECIMAL(19, 2) NOT NULL DEFAULT 50000.00,
    daily_transfer_limit DECIMAL(19, 2) NOT NULL DEFAULT 200000.00,
    minimum_balance DECIMAL(19, 2) NOT NULL DEFAULT 0.00,
    interest_rate DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    overdraft_limit DECIMAL(19, 2) NOT NULL DEFAULT 0.00,
    employer_name VARCHAR(120) NULL,
    ifsc_code VARCHAR(20) NOT NULL DEFAULT 'SMRT0001001',
    branch_name VARCHAR(100) NOT NULL DEFAULT 'SmartBank Digital Main Branch',
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_accounts_customer FOREIGN KEY (customer_id) REFERENCES customers(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_accounts_type_config FOREIGN KEY (account_type_id) REFERENCES account_types(id),
    INDEX idx_accounts_number (account_number),
    INDEX idx_accounts_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS atm_cards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT NOT NULL UNIQUE,
    card_number VARCHAR(20) NOT NULL UNIQUE,
    card_holder_name VARCHAR(120) NOT NULL,
    expiry_date VARCHAR(10) NOT NULL,
    pin_hash VARCHAR(255) NULL,
    pin_set BOOLEAN NOT NULL DEFAULT FALSE,
    failed_pin_attempts INT NOT NULL DEFAULT 0,
    pin_locked_until DATETIME NULL,
    card_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cards_account FOREIGN KEY (account_id) REFERENCES bank_accounts(id) ON DELETE CASCADE,
    INDEX idx_cards_number (card_number)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    txn_kind VARCHAR(30) NOT NULL,
    transaction_ref VARCHAR(40) NOT NULL UNIQUE,
    idempotency_key VARCHAR(80) NULL UNIQUE,
    account_id BIGINT NOT NULL,
    counterparty_account_number VARCHAR(20) NULL,
    transaction_type VARCHAR(30) NOT NULL,
    direction VARCHAR(10) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    balance_after DECIMAL(19, 2) NOT NULL,
    remarks VARCHAR(255) NULL,
    channel VARCHAR(20) NOT NULL DEFAULT 'WEB',
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    flagged_suspicious BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_transactions_account FOREIGN KEY (account_id) REFERENCES bank_accounts(id) ON DELETE CASCADE,
    INDEX idx_txn_ref (transaction_ref),
    INDEX idx_txn_account_created (account_id, created_at),
    INDEX idx_txn_type (transaction_type),
    INDEX idx_txn_suspicious (flagged_suspicious),
    INDEX idx_txn_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS transaction_receipts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id BIGINT NOT NULL UNIQUE,
    receipt_number VARCHAR(50) NOT NULL UNIQUE,
    terminal_id VARCHAR(40) NOT NULL,
    masked_account_number VARCHAR(30) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    transaction_type VARCHAR(30) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    balance_after DECIMAL(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    receipt_summary VARCHAR(400) NOT NULL,
    issued_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_receipts_transaction FOREIGN KEY (transaction_id) REFERENCES transactions(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS beneficiaries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    beneficiary_name VARCHAR(120) NOT NULL,
    account_number VARCHAR(20) NOT NULL,
    bank_name VARCHAR(100) NOT NULL DEFAULT 'SmartBank',
    ifsc_code VARCHAR(20) NOT NULL DEFAULT 'SMRT0001001',
    nickname VARCHAR(60) NULL,
    verified BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_beneficiaries_customer FOREIGN KEY (customer_id) REFERENCES customers(user_id) ON DELETE CASCADE,
    UNIQUE KEY uk_customer_beneficiary_acct (customer_id, account_number),
    INDEX idx_beneficiaries_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500) NOT NULL,
    category VARCHAR(30) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (user_id, is_read)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT NULL,
    actor_identifier VARCHAR(80) NOT NULL,
    actor_role VARCHAR(30) NOT NULL,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id VARCHAR(80) NULL,
    details VARCHAR(500) NULL,
    ip_address VARCHAR(60) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_audit_actor (actor_user_id),
    INDEX idx_audit_action (action),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bank_announcements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    content VARCHAR(600) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'INFO',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS support_tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_ref VARCHAR(30) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    subject VARCHAR(150) NOT NULL,
    category VARCHAR(40) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    admin_response VARCHAR(600) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_support_customer FOREIGN KEY (customer_id) REFERENCES customers(user_id) ON DELETE CASCADE,
    INDEX idx_support_customer (customer_id)
) ENGINE=InnoDB;
