package com.smartbank.service.impl;

import com.smartbank.dto.account.AccountSummaryDto;
import com.smartbank.dto.atm.AtmAuthRequest;
import com.smartbank.dto.atm.AtmAuthResponse;
import com.smartbank.dto.atm.ChangePinRequest;
import com.smartbank.dto.transaction.TransactionDto;
import com.smartbank.dto.transaction.WithdrawRequest;
import com.smartbank.entity.Account;
import com.smartbank.entity.AtmCard;
import com.smartbank.entity.User;
import com.smartbank.enums.AccountStatus;
import com.smartbank.enums.TransactionChannel;
import com.smartbank.enums.TransactionType;
import com.smartbank.exception.AccountInactiveException;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.AccountRepository;
import com.smartbank.repository.AtmCardRepository;
import com.smartbank.repository.TransactionRepository;
import com.smartbank.security.AuthenticatedUser;
import com.smartbank.security.JwtService;
import com.smartbank.service.*;
import com.smartbank.util.BankingUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class AtmServiceImpl implements AtmService {

    private final AtmCardRepository atmCardRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final PinService pinService;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AtmServiceImpl(
            AtmCardRepository atmCardRepository,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            PinService pinService,
            AccountService accountService,
            TransactionService transactionService,
            JwtService jwtService,
            AuditLogService auditLogService) {
        this.atmCardRepository = atmCardRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.pinService = pinService;
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public AtmAuthResponse authenticateAtm(AtmAuthRequest request) {
        String input = request.cardOrAccountNumber().replaceAll("\\s+", "");
        AtmCard card = atmCardRepository.findByCardNumber(input)
                .or(() -> accountRepository.findByAccountNumber(input)
                        .flatMap(acc -> atmCardRepository.findByAccountId(acc.getId())))
                .orElseThrow(() -> new ResourceNotFoundException("Card or account number not recognized"));

        Account account = card.getAccount();
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountInactiveException("Account is " + account.getStatus() + " and cannot access ATM services");
        }

        pinService.verifyPin(card, request.pin());

        User user = account.getCustomer();
        AuthenticatedUser authUser = new AuthenticatedUser(user);
        String atmToken = jwtService.generateAtmSessionToken(authUser, card.getCardNumber());

        BigDecimal todayWithdrawn = transactionRepository.sumAmountByAccountAndTypeSince(
                account.getId(), TransactionType.WITHDRAWAL, LocalDate.now().atStartOfDay());

        auditLogService.log(user.getId(), user.getUsername(), user.getRole().name(),
                "ATM_LOGIN", "ATM_CARD", card.getId().toString(),
                "ATM session started for card " + BankingUtils.maskCardNumber(card.getCardNumber()), "SUCCESS");

        return new AtmAuthResponse(
                atmToken,
                card.getCardHolderName(),
                BankingUtils.maskCardNumber(card.getCardNumber()),
                BankingUtils.maskAccountNumber(account.getAccountNumber()),
                account.getAccountType().name(),
                account.getBalance(),
                account.getDailyWithdrawalLimit(),
                todayWithdrawn
        );
    }

    @Override
    public AccountSummaryDto getAtmBalance(Long userId) {
        return accountService.getAccountSummary(userId);
    }

    @Override
    public TransactionDto atmWithdraw(Long userId, WithdrawRequest request) {
        return transactionService.withdraw(userId, request, TransactionChannel.ATM);
    }

    @Override
    public List<TransactionDto> atmMiniStatement(Long userId) {
        return transactionService.getMiniStatement(userId);
    }

    @Override
    public void atmChangePin(Long userId, ChangePinRequest request) {
        pinService.changePin(userId, request);
    }
}
