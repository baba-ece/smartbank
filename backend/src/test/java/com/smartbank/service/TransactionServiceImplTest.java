package com.smartbank.service;

import com.smartbank.dto.transaction.DepositRequest;
import com.smartbank.dto.transaction.TransactionDto;
import com.smartbank.dto.transaction.TransferRequest;
import com.smartbank.dto.transaction.WithdrawRequest;
import com.smartbank.entity.*;
import com.smartbank.enums.*;
import com.smartbank.exception.*;
import com.smartbank.repository.AccountRepository;
import com.smartbank.repository.AtmCardRepository;
import com.smartbank.repository.TransactionRepository;
import com.smartbank.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock private AccountRepository accountRepository;
    @Mock private AtmCardRepository atmCardRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountService accountService;
    @Mock private PinService pinService;
    @Mock private NotificationService notificationService;
    @Mock private AuditLogService auditLogService;

    private TransactionServiceImpl transactionService;

    private Account senderAccount;
    private Account receiverAccount;
    private AtmCard senderCard;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionServiceImpl(
                accountRepository,
                atmCardRepository,
                transactionRepository,
                accountService,
                pinService,
                notificationService,
                auditLogService,
                new BigDecimal("50000.00")
        );

        Customer c1 = new Customer();
        c1.setId(1L);
        c1.setUsername("SB100001");
        c1.setRole(Role.CUSTOMER);
        c1.setCustomerId("SB100001");
        c1.setFullName("Aarav Sharma");

        senderAccount = new SavingsAccount(c1, "401100001001", new BigDecimal("10000.00"));
        senderAccount.setId(10L);
        senderAccount.setStatus(AccountStatus.ACTIVE);

        senderCard = new AtmCard();
        senderCard.setId(100L);
        senderCard.setAccount(senderAccount);
        senderCard.setPinSet(true);

        Customer c2 = new Customer();
        c2.setId(2L);
        c2.setUsername("SB100002");
        c2.setRole(Role.CUSTOMER);
        c2.setCustomerId("SB100002");
        c2.setFullName("Priya Nair");

        receiverAccount = new CurrentAccount(c2, "401100001002", new BigDecimal("5000.00"));
        receiverAccount.setId(20L);
        receiverAccount.setStatus(AccountStatus.ACTIVE);
    }

    @Test
    void deposit_shouldIncreaseBalanceAndSaveTransaction() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionDto result = transactionService.deposit(
                1L, new DepositRequest(new BigDecimal("2500.00"), "Salary", "key-dep-1"), TransactionChannel.WEB);

        assertEquals(new BigDecimal("12500.00"), senderAccount.getBalance());
        assertEquals(new BigDecimal("12500.00"), result.balanceAfter());
        assertEquals("DEPOSIT", result.transactionType());
        verify(notificationService).notify(any(), any(), any(), eq(NotificationCategory.TRANSACTION));
    }

    @Test
    void withdraw_shouldThrowInsufficientBalance_whenAmountExceedsBalance() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(atmCardRepository.findByAccountId(10L)).thenReturn(Optional.of(senderCard));

        WithdrawRequest request = new WithdrawRequest(new BigDecimal("25000.00"), "1234", "ATM", "key-wd-1");
        assertThrows(InsufficientBalanceException.class,
                () -> transactionService.withdraw(1L, request, TransactionChannel.ATM));
        assertEquals(new BigDecimal("10000.00"), senderAccount.getBalance());
    }

    @Test
    void withdraw_shouldThrowLimitExceeded_whenDailyLimitReached() {
        senderAccount.deposit(new BigDecimal("90000.00"));
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(atmCardRepository.findByAccountId(10L)).thenReturn(Optional.of(senderCard));
        when(transactionRepository.sumAmountByAccountAndTypeSince(eq(10L), eq(TransactionType.WITHDRAWAL), any()))
                .thenReturn(new BigDecimal("45000.00"));

        WithdrawRequest request = new WithdrawRequest(new BigDecimal("10000.00"), "1234", "ATM", "key-wd-2");
        assertThrows(LimitExceededException.class,
                () -> transactionService.withdraw(1L, request, TransactionChannel.ATM));
    }

    @Test
    void transfer_shouldRejectDuplicateIdempotencyKey() {
        when(transactionRepository.findByIdempotencyKey("dup-key-1"))
                .thenReturn(Optional.of(TransferTransaction.outgoing(TransactionType.TRANSFER_OUT)));
        TransferRequest request = new TransferRequest("401100001002", new BigDecimal("500.00"), "1234", "Rent", "dup-key-1");

        assertThrows(DuplicateTransactionException.class, () -> transactionService.transfer(1L, request));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void transfer_shouldUpdateBothAccountsAtomically() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        when(accountRepository.findByAccountNumber("401100001002")).thenReturn(Optional.of(receiverAccount));
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(receiverAccount));
        when(atmCardRepository.findByAccountId(10L)).thenReturn(Optional.of(senderCard));
        when(transactionRepository.sumAmountByAccountAndTypeSince(eq(10L), eq(TransactionType.TRANSFER_OUT), any()))
                .thenReturn(BigDecimal.ZERO);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransferRequest request = new TransferRequest("401100001002", new BigDecimal("3000.00"), "1234", "Invoice", "xfer-1");
        TransactionDto result = transactionService.transfer(1L, request);

        assertEquals(new BigDecimal("7000.00"), senderAccount.getBalance());
        assertEquals(new BigDecimal("8000.00"), receiverAccount.getBalance());
        assertEquals("TRANSFER_OUT", result.transactionType());
        verify(transactionRepository, times(2)).save(any(Transaction.class));
    }

    @Test
    void transfer_shouldRejectSelfTransfer() {
        when(accountService.getPrimaryAccountByUserId(1L)).thenReturn(senderAccount);
        TransferRequest request = new TransferRequest("401100001001", new BigDecimal("500.00"), "1234", "Self", "xfer-self");

        assertThrows(BadRequestException.class, () -> transactionService.transfer(1L, request));
    }
}
