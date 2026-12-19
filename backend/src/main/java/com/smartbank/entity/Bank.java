package com.smartbank.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents the banking institution and demonstrates Association/Aggregation
 * with Customer and BankEmployee entities.
 */
@Entity
@Table(name = "banks")
public class Bank extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bank_code", nullable = false, unique = true, length = 20)
    private String bankCode;

    @Column(name = "bank_name", nullable = false, length = 120)
    private String bankName;

    @Column(name = "ifsc_prefix", nullable = false, length = 15)
    private String ifscPrefix;

    @Column(name = "headquarters_address", nullable = false, length = 255)
    private String headquartersAddress;

    @Column(name = "support_email", nullable = false, length = 120)
    private String supportEmail;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "bank", fetch = FetchType.LAZY)
    private List<Customer> customers = new ArrayList<>();

    @OneToMany(mappedBy = "bank", fetch = FetchType.LAZY)
    private List<BankEmployee> employees = new ArrayList<>();

    protected Bank() {
    }

    public Bank(String bankCode, String bankName, String ifscPrefix, String headquartersAddress, String supportEmail) {
        this.bankCode = bankCode;
        this.bankName = bankName;
        this.ifscPrefix = ifscPrefix;
        this.headquartersAddress = headquartersAddress;
        this.supportEmail = supportEmail;
    }

    public void registerCustomer(Customer customer) {
        if (customer != null && !customers.contains(customer)) {
            customers.add(customer);
            customer.setBank(this);
        }
    }

    public void registerEmployee(BankEmployee employee) {
        if (employee != null && !employees.contains(employee)) {
            employees.add(employee);
            employee.setBank(this);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBankCode() { return bankCode; }
    public void setBankCode(String bankCode) { this.bankCode = bankCode; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getIfscPrefix() { return ifscPrefix; }
    public void setIfscPrefix(String ifscPrefix) { this.ifscPrefix = ifscPrefix; }

    public String getHeadquartersAddress() { return headquartersAddress; }
    public void setHeadquartersAddress(String headquartersAddress) { this.headquartersAddress = headquartersAddress; }

    public String getSupportEmail() { return supportEmail; }
    public void setSupportEmail(String supportEmail) { this.supportEmail = supportEmail; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public List<Customer> getCustomers() { return Collections.unmodifiableList(customers); }

    public List<BankEmployee> getEmployees() { return Collections.unmodifiableList(employees); }
}
