package com.smartbank.service.impl;

import com.smartbank.dto.account.*;
import com.smartbank.dto.transaction.TransactionDto;
import com.smartbank.entity.Account;
import com.smartbank.entity.AtmCard;
import com.smartbank.entity.Customer;
import com.smartbank.entity.Transaction;
import com.smartbank.enums.TransactionDirection;
import com.smartbank.enums.TransactionStatus;
import com.smartbank.enums.TransactionType;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.*;
import com.smartbank.service.AccountService;
import com.smartbank.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class AccountServiceImpl implements AccountService {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final AtmCardRepository atmCardRepository;
    private final TransactionRepository transactionRepository;
    private final NotificationRepository notificationRepository;

    public AccountServiceImpl(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            AtmCardRepository atmCardRepository,
            TransactionRepository transactionRepository,
            NotificationRepository notificationRepository) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.atmCardRepository = atmCardRepository;
        this.transactionRepository = transactionRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AccountSummaryDto getAccountSummary(Long userId) {
        Account account = getPrimaryAccountByUserId(userId);
        AtmCard card = atmCardRepository.findByAccountId(account.getId()).orElse(null);
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        BigDecimal todayWithdrawn = transactionRepository.sumAmountByAccountAndTypeSince(
                account.getId(), TransactionType.WITHDRAWAL, startOfToday);
        BigDecimal todayTransferred = transactionRepository.sumAmountByAccountAndTypeSince(
                account.getId(), TransactionType.TRANSFER_OUT, startOfToday);
        return DtoMapper.toAccountSummary(account, card, todayWithdrawn, todayTransferred);
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryDto getDashboardSummary(Long userId) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        Account account = getPrimaryAccountByUserId(userId);
        AccountSummaryDto accountSummary = getAccountSummary(userId);
        ProfileDto profile = DtoMapper.toProfileDto(customer, account);

        LocalDateTime sixMonthsAgo = YearMonth.now().minusMonths(5).atDay(1).atStartOfDay();
        List<Transaction> recentHalfYear = transactionRepository
                .findByAccountIdAndCreatedAtAfterOrderByCreatedAtAsc(account.getId(), sixMonthsAgo);

        YearMonth currentMonth = YearMonth.now();
        BigDecimal monthlyIncome = BigDecimal.ZERO;
        BigDecimal monthlySpending = BigDecimal.ZERO;

        Map<YearMonth, BigDecimal[]> monthlyBuckets = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            monthlyBuckets.put(currentMonth.minusMonths(i), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        for (Transaction t : recentHalfYear) {
            if (t.getStatus() != TransactionStatus.SUCCESS) {
                continue;
            }
            YearMonth ym = YearMonth.from(t.getCreatedAt());
            BigDecimal[] pair = monthlyBuckets.get(ym);
            if (pair != null) {
                if (t.getDirection() == TransactionDirection.CREDIT) {
                    pair[0] = pair[0].add(t.getAmount());
                } else {
                    pair[1] = pair[1].add(t.getAmount());
                }
            }
            if (ym.equals(currentMonth)) {
                if (t.getDirection() == TransactionDirection.CREDIT) {
                    monthlyIncome = monthlyIncome.add(t.getAmount());
                } else {
                    monthlySpending = monthlySpending.add(t.getAmount());
                }
            }
        }

        List<MonthlyAnalyticsPoint> analytics = monthlyBuckets.entrySet().stream()
                .map(entry -> new MonthlyAnalyticsPoint(
                        entry.getKey().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                        entry.getValue()[0],
                        entry.getValue()[1]
                ))
                .toList();

        List<TransactionDto> recentTxns = transactionRepository
                .findTop10ByAccountIdOrderByCreatedAtDescIdDesc(account.getId())
                .stream()
                .limit(6)
                .map(DtoMapper::toTransactionDto)
                .toList();

        long unread = notificationRepository.countByUserIdAndReadFalse(userId);

        return new DashboardSummaryDto(
                profile,
                accountSummary,
                monthlyIncome,
                monthlySpending,
                unread,
                recentTxns,
                analytics
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileDto getProfile(Long userId) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        Account account = getPrimaryAccountByUserId(userId);
        return DtoMapper.toProfileDto(customer, account);
    }

    @Override
    @Transactional
    public ProfileDto updateProfile(Long userId, UpdateProfileRequest request) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        customer.updateContactProfile(request.fullName(), request.phone(), request.address());
        Customer savedCustomer = customerRepository.save(customer);

        Account account = getPrimaryAccountByUserId(userId);
        atmCardRepository.findByAccountId(account.getId()).ifPresent(card -> {
            card.setCardHolderName(savedCustomer.getFullName().toUpperCase());
            atmCardRepository.save(card);
        });
        return DtoMapper.toProfileDto(savedCustomer, account);
    }

    @Override
    @Transactional(readOnly = true)
    public Account getPrimaryAccountByUserId(Long userId) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        return accountRepository.findFirstByCustomerIdOrderByIdAsc(customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
    }
}
