package com.smartbank.config;

import com.smartbank.entity.*;
import com.smartbank.enums.*;
import com.smartbank.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String DEMO_CUSTOMER_PASSWORD = "Customer@123";

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final BankRepository bankRepository;
    private final AccountTypeConfigRepository accountTypeConfigRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final AtmCardRepository atmCardRepository;
    private final TransactionRepository transactionRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final NotificationRepository notificationRepository;
    private final BankAnnouncementRepository announcementRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            AdminRepository adminRepository,
            BankRepository bankRepository,
            AccountTypeConfigRepository accountTypeConfigRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            AtmCardRepository atmCardRepository,
            TransactionRepository transactionRepository,
            BeneficiaryRepository beneficiaryRepository,
            NotificationRepository notificationRepository,
            BankAnnouncementRepository announcementRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.bankRepository = bankRepository;
        this.accountTypeConfigRepository = accountTypeConfigRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.atmCardRepository = atmCardRepository;
        this.transactionRepository = transactionRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.notificationRepository = notificationRepository;
        this.announcementRepository = announcementRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Bank defaultBank = seedDefaultBank();
        seedAccountTypeConfigs();

        if (userRepository.count() > 0) {
            return;
        }
        log.info("Seeding initial SmartBank demo accounts and announcements...");

        // Admin user (multilevel inheritance: User -> BankEmployee -> Admin)
        Admin admin = new Admin();
        admin.setUsername("ADMIN001");
        admin.setEmail("admin@smartbank.edu");
        admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
        admin.setFullName("Rajesh Kulkarni");
        admin.setRole(Role.ADMIN);
        admin.setEmployeeId("ADMIN001");
        admin.setDepartment("Digital Banking Risk & Ops");
        admin.setDesignation("Chief Operations Administrator");
        admin.setBank(defaultBank);
        adminRepository.save(admin);

        // Customer 1
        Customer c1 = createCustomerWithAccount(
                defaultBank,
                "SB100001", "aarav.sharma@smartbank.edu",
                "Aarav Sharma", "9876543210", "42 MG Road, Bengaluru, Karnataka",
                LocalDate.of(1998, 5, 14), "ABCDE1234F",
                "401100001001", AccountType.SAVINGS, new BigDecimal("125400.00"),
                "4532000010001001", "1234"
        );

        // Customer 2
        Customer c2 = createCustomerWithAccount(
                defaultBank,
                "SB100002", "priya.nair@smartbank.edu",
                "Priya Nair", "9123456789", "18 Marine Drive, Ernakulam, Kerala",
                LocalDate.of(1999, 9, 22), "FGHIJ5678K",
                "401100001002", AccountType.CURRENT, new BigDecimal("84200.00"),
                "4532000010001002", "4321"
        );

        // Saved beneficiary for Customer 1 -> Customer 2
        Beneficiary b1 = new Beneficiary();
        b1.setCustomer(c1);
        b1.setBeneficiaryName(c2.getFullName());
        b1.setAccountNumber("401100001002");
        b1.setBankName("SmartBank");
        b1.setIfscCode("SMRT0001001");
        b1.setNickname("Priya Business");
        b1.setVerified(true);
        beneficiaryRepository.save(b1);

        // Seed sample announcements
        BankAnnouncement a1 = new BankAnnouncement();
        a1.setTitle("SmartBank 24x7 Instant Transfers Live");
        a1.setContent("Zero-fee instant account-to-account transfers are available round the clock with real-time PIN protection.");
        a1.setSeverity("INFO");
        announcementRepository.save(a1);

        BankAnnouncement a2 = new BankAnnouncement();
        a2.setTitle("Security Reminder: Never Share Your ATM PIN");
        a2.setContent("SmartBank officials never request your password, OTP, or 4-digit ATM PIN. Report suspicious activity via Support.");
        a2.setSeverity("WARNING");
        announcementRepository.save(a2);

        log.info("SmartBank demo data seeded successfully.");
    }

    private Bank seedDefaultBank() {
        return bankRepository.findByBankCode("SMARTBANK")
                .orElseGet(() -> bankRepository.save(new Bank(
                        "SMARTBANK",
                        "SmartBank Digital",
                        "SMRT",
                        "SmartBank Digital Tower, MG Road, Bengaluru, Karnataka",
                        "support@smartbank.edu"
                )));
    }

    private void seedAccountTypeConfigs() {
        seedConfigIfMissing(
                AccountType.SAVINGS, "Savings Account",
                SavingsAccount.DEFAULT_MIN_BALANCE, SavingsAccount.DEFAULT_INTEREST_RATE,
                SavingsAccount.DEFAULT_WITHDRAWAL_LIMIT, SavingsAccount.DEFAULT_TRANSFER_LIMIT,
                BigDecimal.ZERO,
                "Personal savings account with INR 1,000 minimum balance and 4.00% p.a. interest."
        );
        seedConfigIfMissing(
                AccountType.CURRENT, "Current Account",
                BigDecimal.ZERO, BigDecimal.ZERO,
                CurrentAccount.DEFAULT_WITHDRAWAL_LIMIT, CurrentAccount.DEFAULT_TRANSFER_LIMIT,
                CurrentAccount.DEFAULT_OVERDRAFT_LIMIT,
                "Business current account with INR 25,000 overdraft facility and elevated daily limits."
        );
        seedConfigIfMissing(
                AccountType.SALARY, "Salary Account",
                BigDecimal.ZERO, SalaryAccount.DEFAULT_INTEREST_RATE,
                SalaryAccount.DEFAULT_WITHDRAWAL_LIMIT, SalaryAccount.DEFAULT_TRANSFER_LIMIT,
                BigDecimal.ZERO,
                "Zero-balance privilege salary account earning 3.50% p.a. interest."
        );
    }

    private void seedConfigIfMissing(
            AccountType code, String displayName,
            BigDecimal minBalance, BigDecimal interestRate,
            BigDecimal withdrawalLimit, BigDecimal transferLimit,
            BigDecimal overdraftLimit, String description) {
        if (accountTypeConfigRepository.findByCode(code).isEmpty()) {
            accountTypeConfigRepository.save(new AccountTypeConfig(
                    code, displayName, minBalance, interestRate,
                    withdrawalLimit, transferLimit, overdraftLimit, description
            ));
        }
    }

    private Customer createCustomerWithAccount(
            Bank bank,
            String customerId, String email,
            String fullName, String phone, String address,
            LocalDate dob, String pan,
            String accountNumber, AccountType type, BigDecimal balance,
            String cardNumber, String rawPin) {
        Customer customer = new Customer();
        customer.setUsername(customerId);
        customer.setEmail(email);
        customer.setPasswordHash(passwordEncoder.encode(DEMO_CUSTOMER_PASSWORD));
        customer.setFullName(fullName);
        customer.setRole(Role.CUSTOMER);
        customer.setCustomerId(customerId);
        customer.setPhone(phone);
        customer.setAddress(address);
        customer.setDateOfBirth(dob);
        customer.setPanNumber(pan);
        customer.setBank(bank);
        customer = customerRepository.save(customer);

        AccountTypeConfig config = accountTypeConfigRepository.findByCode(type).orElse(null);
        Account account = AccountFactory.createAccount(type, customer, accountNumber, balance, null, config);
        account.setStatus(AccountStatus.ACTIVE);
        account = accountRepository.save(account);

        AtmCard card = new AtmCard();
        card.setAccount(account);
        card.setCardNumber(cardNumber);
        card.setCardHolderName(fullName.toUpperCase());
        card.setExpiryDate("12/31");
        card.updateEncodedPin(passwordEncoder.encode(rawPin));
        atmCardRepository.save(card);

        DepositTransaction initial = createOpeningTransaction(account, accountNumber, balance);
        transactionRepository.save(initial);

        Notification welcome = new Notification();
        welcome.setUser(customer);
        welcome.setTitle("Welcome to SmartBank Digital");
        welcome.setMessage("Your " + type + " account (" + accountNumber + ") and ATM card are active.");
        welcome.setCategory(NotificationCategory.SYSTEM);
        notificationRepository.save(welcome);

        return customer;
    }

    private DepositTransaction createOpeningTransaction(Account account, String accountNumber, BigDecimal balance) {
        DepositTransaction initial = new DepositTransaction();
        initial.setTransactionRef("SBSEED" + accountNumber.substring(8));
        initial.setAccount(account);
        initial.setAmount(balance);
        initial.setBalanceAfter(balance);
        initial.setRemarks("Opening Account Balance");
        initial.setChannel(TransactionChannel.WEB);
        initial.setStatus(TransactionStatus.SUCCESS);
        initial.generateReceipt("WEB-PORTAL");
        return initial;
    }
}
