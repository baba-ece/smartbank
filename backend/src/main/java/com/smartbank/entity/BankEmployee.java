package com.smartbank.entity;

import com.smartbank.enums.Role;
import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * BankEmployee entity inheriting authentication and identity state from User.
 * Represents branch officers, tellers, and operations staff.
 */
@Entity
@Table(name = "employees")
@PrimaryKeyJoinColumn(name = "user_id")
@DiscriminatorValue("EMPLOYEE")
public class BankEmployee extends User {

    @Column(name = "employee_id", nullable = false, unique = true, length = 30)
    private String employeeId;

    @Column(nullable = false, length = 80)
    private String department;

    @Column(nullable = false, length = 80)
    private String designation;

    @Column(name = "branch_code", nullable = false, length = 20)
    private String branchCode = "SMRT0001001";

    @Column(name = "hire_date")
    private LocalDate hireDate = LocalDate.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_id")
    private Bank bank;

    public BankEmployee() {
        setRole(Role.EMPLOYEE);
    }

    @Override
    public String getPortalType() {
        return "STAFF_BRANCH_OPERATIONS";
    }

    @Override
    public String getAccessScopeSummary() {
        return "Customer KYC verification, branch service desk, and operational support";
    }

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }

    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }

    public LocalDate getHireDate() { return hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }

    public Bank getBank() { return bank; }
    public void setBank(Bank bank) { this.bank = bank; }
}
