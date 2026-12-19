package com.smartbank.config;

import com.smartbank.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smartbank_seeder_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "smartbank.jwt.secret=U21hcnRCYW5rVGVzdEpXVFNlY3JldEtleUZvckhTNTEyQXV0aGVudGljYXRpb24yMDI2",
        "smartbank.security.rate-limit.auth-per-minute=1000",
        "smartbank.security.rate-limit.transaction-per-minute=1000"
})
@AutoConfigureMockMvc
@ActiveProfiles("seeder")
class DataSeederTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private BankRepository bankRepository;
    @Autowired private AccountTypeConfigRepository accountTypeConfigRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private AccountRepository accountRepository;
    @Autowired private TransactionReceiptRepository receiptRepository;

    @Test
    void dataSeeder_populatesAllEntitiesAndDemoLoginsWork() throws Exception {
        assertTrue(bankRepository.findByBankCode("SMARTBANK").isPresent());
        assertEquals(3, accountTypeConfigRepository.count());
        assertTrue(adminRepository.findByEmployeeId("ADMIN001").isPresent());
        assertEquals(2, customerRepository.count());
        assertEquals(2, accountRepository.count());
        assertEquals(2, receiptRepository.count());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier": "ADMIN001", "password": "Admin@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier": "SB100001", "password": "Customer@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.primaryAccountNumber").value("401100001001"));
    }
}
