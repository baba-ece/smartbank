package com.smartbank.util;

import com.smartbank.dto.account.AccountSummaryDto;
import com.smartbank.dto.account.ProfileDto;
import com.smartbank.dto.admin.AdminCustomerDto;
import com.smartbank.dto.admin.AdminTransactionDto;
import com.smartbank.dto.admin.AuditLogDto;
import com.smartbank.dto.beneficiary.BeneficiaryDto;
import com.smartbank.dto.notification.NotificationDto;
import com.smartbank.dto.support.AnnouncementDto;
import com.smartbank.dto.support.SupportTicketDto;
import com.smartbank.dto.transaction.PageResponse;
import com.smartbank.dto.transaction.TransactionDto;
import com.smartbank.entity.*;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;

public final class DtoMapper {

    private DtoMapper() {}

    public static TransactionDto toTransactionDto(Transaction t) {
        return new TransactionDto(
                t.getId(),
                t.getTransactionRef(),
                t.getTransactionType().name(),
                t.getDirection().name(),
                t.getAmount(),
                t.getBalanceAfter(),
                t.getCounterpartyAccountNumber(),
                t.getRemarks(),
                t.getChannel().name(),
                t.getStatus().name(),
                t.isFlaggedSuspicious(),
                t.getCreatedAt()
        );
    }

    public static AccountSummaryDto toAccountSummary(
            Account account,
            AtmCard card,
            BigDecimal todayWithdrawn,
            BigDecimal todayTransferred) {
        return new AccountSummaryDto(
                account.getId(),
                account.getAccountNumber(),
                BankingUtils.maskAccountNumber(account.getAccountNumber()),
                account.getAccountType().name(),
                account.getBalance(),
                account.getCurrency(),
                account.getStatus().name(),
                account.getDailyWithdrawalLimit(),
                account.getDailyTransferLimit(),
                todayWithdrawn,
                todayTransferred,
                account.getIfscCode(),
                account.getBranchName(),
                card != null ? BankingUtils.maskCardNumber(card.getCardNumber()) : "N/A",
                card != null && card.isPinSet(),
                card != null ? card.getCardStatus().name() : "NONE",
                account.getCreatedAt()
        );
    }

    public static ProfileDto toProfileDto(Customer c, Account account) {
        return new ProfileDto(
                c.getCustomerId(),
                c.getFullName(),
                c.getEmail(),
                c.getPhone(),
                c.getAddress(),
                c.getDateOfBirth(),
                c.getPanNumber(),
                c.getKycStatus(),
                account.getAccountNumber(),
                BankingUtils.maskAccountNumber(account.getAccountNumber()),
                account.getAccountType().name(),
                account.getBranchName()
        );
    }

    public static BeneficiaryDto toBeneficiaryDto(Beneficiary b) {
        return new BeneficiaryDto(
                b.getId(),
                b.getBeneficiaryName(),
                b.getAccountNumber(),
                BankingUtils.maskAccountNumber(b.getAccountNumber()),
                b.getBankName(),
                b.getIfscCode(),
                b.getNickname(),
                b.isVerified(),
                b.getCreatedAt()
        );
    }

    public static NotificationDto toNotificationDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getCategory().name(),
                n.isRead(),
                n.getCreatedAt()
        );
    }

    public static AdminCustomerDto toAdminCustomerDto(Customer c, Account account) {
        return new AdminCustomerDto(
                c.getId(),
                c.getCustomerId(),
                c.getFullName(),
                c.getEmail(),
                c.getPhone(),
                c.getAddress(),
                c.getKycStatus(),
                account != null ? account.getId() : null,
                account != null ? account.getAccountNumber() : null,
                account != null ? account.getAccountType().name() : null,
                account != null ? account.getBalance() : BigDecimal.ZERO,
                account != null ? account.getStatus().name() : "NONE",
                c.isEnabled(),
                c.getCreatedAt()
        );
    }

    public static AdminTransactionDto toAdminTransactionDto(Transaction t) {
        return new AdminTransactionDto(
                t.getId(),
                t.getTransactionRef(),
                t.getAccount().getAccountNumber(),
                t.getAccount().getCustomer().getFullName(),
                t.getTransactionType().name(),
                t.getDirection().name(),
                t.getAmount(),
                t.getBalanceAfter(),
                t.getCounterpartyAccountNumber(),
                t.getChannel().name(),
                t.getStatus().name(),
                t.isFlaggedSuspicious(),
                t.getRemarks(),
                t.getCreatedAt()
        );
    }

    public static AuditLogDto toAuditLogDto(AuditLog log) {
        return new AuditLogDto(
                log.getId(),
                log.getActorIdentifier(),
                log.getActorRole(),
                log.getAction(),
                log.getResourceType(),
                log.getResourceId(),
                log.getDetails(),
                log.getIpAddress(),
                log.getStatus(),
                log.getCreatedAt()
        );
    }

    public static AnnouncementDto toAnnouncementDto(BankAnnouncement a) {
        return new AnnouncementDto(a.getId(), a.getTitle(), a.getContent(), a.getSeverity(), a.getCreatedAt());
    }

    public static SupportTicketDto toSupportTicketDto(SupportTicket t) {
        return new SupportTicketDto(
                t.getId(),
                t.getTicketRef(),
                t.getCustomer().getFullName(),
                t.getCustomer().getCustomerId(),
                t.getSubject(),
                t.getCategory(),
                t.getDescription(),
                t.getStatus().name(),
                t.getAdminResponse(),
                t.getCreatedAt()
        );
    }

    public static <T> PageResponse<T> toPageResponse(Page<?> page, List<T> content) {
        return new PageResponse<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
