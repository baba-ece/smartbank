package com.smartbank.entity;

import com.smartbank.enums.Role;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Customer entity inheriting authentication and identity behavior from User.
 * Demonstrates Inheritance (Customer extends User), Encapsulation, and Composition/Association
 * with Bank and Account.
 */
@Entity
@Table(name = "customers", indexes = {
        @Index(name = "idx_customers_customer_id", columnList = "customer_id"),
        @Index(name = "idx_customers_phone", columnList = "phone")
})
@PrimaryKeyJoinColumn(name = "user_id")
@DiscriminatorValue("CUSTOMER")
public class Customer extends User {

    @Column(name = "customer_id", nullable = false, unique = true, length = 20)
    private String customerId;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "pan_number", length = 20)
    private String panNumber;

    @Column(name = "kyc_status", nullable = false, length = 20)
    private String kycStatus = "VERIFIED";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_id")
    private Bank bank;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Account> accounts = new ArrayList<>();

    public Customer() {
        setRole(Role.CUSTOMER);
    }

    @Override
    public String getPortalType() {
        return "CUSTOMER_INTERNET_BANKING";
    }

    @Override
    public String getAccessScopeSummary() {
        return "Self-service account enquiry, deposits, ATM withdrawals, fund transfers, PIN & beneficiary management";
    }

    public void updateContactProfile(String fullName, String phone, String address) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required");
        }
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Phone number is required");
        }
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Address is required");
        }
        setFullName(fullName.trim());
        this.phone = phone.trim();
        this.address = address.trim();
    }

    public void addAccount(Account account) {
        if (account != null && !accounts.contains(account)) {
            accounts.add(account);
            account.setCustomer(this);
        }
    }

    public List<Account> getAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getPanNumber() { return panNumber; }
    public void setPanNumber(String panNumber) { this.panNumber = panNumber; }

    public String getKycStatus() { return kycStatus; }
    public void setKycStatus(String kycStatus) { this.kycStatus = kycStatus; }

    public Bank getBank() { return bank; }
    public void setBank(Bank bank) { this.bank = bank; }
}
