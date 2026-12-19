package com.smartbank;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbank.entity.Admin;
import com.smartbank.enums.Role;
import com.smartbank.repository.AdminRepository;
import com.smartbank.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmartBankIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void ensureAdminSeeded() {
        if (!userRepository.existsByUsername("ADMIN_TEST")) {
            Admin admin = new Admin();
            admin.setUsername("ADMIN_TEST");
            admin.setEmail("admintest@smartbank.edu");
            admin.setPasswordHash(passwordEncoder.encode("AdminTest@123"));
            admin.setFullName("Test Admin");
            admin.setRole(Role.ADMIN);
            admin.setEmployeeId("ADMIN_TEST");
            admin.setDepartment("Risk");
            admin.setDesignation("Manager");
            adminRepository.save(admin);
        }
    }

    @Test
    void fullBankingWorkflow_endToEnd() throws Exception {
        // 1. Register Customer A
        String regA = """
                {
                  "fullName": "Rohan Verma",
                  "email": "rohan.test@smartbank.edu",
                  "phone": "9876500001",
                  "address": "10 Park Street, Kolkata",
                  "accountType": "SAVINGS",
                  "initialDeposit": 15000.00,
                  "password": "Password@123",
                  "atmPin": "2468"
                }
                """;

        MvcResult resA = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode dataA = objectMapper.readTree(resA.getResponse().getContentAsString()).get("data");
        String tokenA = dataA.get("token").asText();
        String acctA = dataA.get("primaryAccountNumber").asText();

        // 2. Register Customer B
        String regB = """
                {
                  "fullName": "Sneha Iyer",
                  "email": "sneha.test@smartbank.edu",
                  "phone": "9876500002",
                  "address": "22 Anna Salai, Chennai",
                  "accountType": "CURRENT",
                  "initialDeposit": 5000.00,
                  "password": "Password@123",
                  "atmPin": "1357"
                }
                """;

        MvcResult resB = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regB))
                .andExpect(status().isCreated())
                .andReturn();
        String acctB = objectMapper.readTree(resB.getResponse().getContentAsString()).get("data").get("primaryAccountNumber").asText();

        // 3. Deposit into A
        mockMvc.perform(post("/api/transactions/deposit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 5000.00, "remarks": "Bonus", "idempotencyKey": "int-dep-1"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.balanceAfter").value(20000.00));

        // 4. Verify beneficiary B before transfer
        mockMvc.perform(get("/api/transactions/verify-beneficiary/" + acctB)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountHolderName").value("Sneha Iyer"));

        // 5. Atomic transfer from A -> B
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "beneficiaryAccountNumber": "%s",
                                  "amount": 4000.00,
                                  "pin": "2468",
                                  "remarks": "Project payment",
                                  "idempotencyKey": "int-xfer-1"
                                }
                                """.formatted(acctB)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.balanceAfter").value(16000.00));

        // 6. Duplicate transfer with same idempotency key must fail with 409
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "beneficiaryAccountNumber": "%s",
                                  "amount": 4000.00,
                                  "pin": "2468",
                                  "remarks": "Duplicate",
                                  "idempotencyKey": "int-xfer-1"
                                }
                                """.formatted(acctB)))
                .andExpect(status().isConflict());

        // 7. ATM Mode authenticate & withdraw
        MvcResult atmAuth = mockMvc.perform(post("/api/atm/authenticate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardOrAccountNumber": "%s", "pin": "2468"}
                                """.formatted(acctA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.atmToken").isNotEmpty())
                .andReturn();
        String atmToken = objectMapper.readTree(atmAuth.getResponse().getContentAsString()).get("data").get("atmToken").asText();

        mockMvc.perform(post("/api/atm/withdraw")
                        .header("Authorization", "Bearer " + atmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 1000.00, "pin": "2468", "remarks": "ATM Cash", "idempotencyKey": "int-atm-1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceAfter").value(15000.00));

        // 8. Export CSV & PDF
        mockMvc.perform(get("/api/transactions/export/csv")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")));

        mockMvc.perform(get("/api/transactions/export/pdf")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/pdf")));

        // 9. Customer cannot access Admin API (403)
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        // 10. Admin login & verify Admin cannot see passwordHash/pinHash
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier": "ADMIN_TEST", "password": "AdminTest@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString()).get("data").get("token").asText();

        MvcResult customersRes = mockMvc.perform(get("/api/admin/customers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(2))))
                .andReturn();
        String customersJson = customersRes.getResponse().getContentAsString();
        assertFalse(customersJson.contains("passwordHash"));
        assertFalse(customersJson.contains("pinHash"));

        // 11. Logout revokes JWT
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/accounts/summary")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isUnauthorized());
    }
}
