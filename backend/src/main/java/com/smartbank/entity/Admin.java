package com.smartbank.entity;

import com.smartbank.enums.Role;
import jakarta.persistence.*;

/**
 * Admin entity demonstrating multilevel inheritance: User -> BankEmployee -> Admin.
 * Inherits core credentials from User and employee metadata from BankEmployee,
 * adding risk/administration clearance controls.
 */
@Entity
@Table(name = "admin_users")
@PrimaryKeyJoinColumn(name = "user_id")
@DiscriminatorValue("ADMIN")
public class Admin extends BankEmployee {

    @Column(name = "admin_level", nullable = false, length = 40)
    private String adminLevel = "CHIEF_ADMIN";

    @Column(name = "security_clearance", nullable = false, length = 40)
    private String securityClearance = "TIER_1";

    @Column(name = "can_approve_high_value", nullable = false)
    private boolean canApproveHighValue = true;

    public Admin() {
        setRole(Role.ADMIN);
    }

    @Override
    public String getPortalType() {
        return "ADMIN_RISK_AND_GOVERNANCE_CONSOLE";
    }

    @Override
    public String getAccessScopeSummary() {
        return "Customer onboarding, account freeze/activation, fraud & failed transaction monitoring, audit governance";
    }

    public String getAdminLevel() { return adminLevel; }
    public void setAdminLevel(String adminLevel) { this.adminLevel = adminLevel; }

    public String getSecurityClearance() { return securityClearance; }
    public void setSecurityClearance(String securityClearance) { this.securityClearance = securityClearance; }

    public boolean isCanApproveHighValue() { return canApproveHighValue; }
    public void setCanApproveHighValue(boolean canApproveHighValue) { this.canApproveHighValue = canApproveHighValue; }
}
