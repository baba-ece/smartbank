package com.smartbank.service.impl;

import com.smartbank.dto.beneficiary.BeneficiaryDto;
import com.smartbank.dto.beneficiary.BeneficiaryRequest;
import com.smartbank.entity.Account;
import com.smartbank.entity.Beneficiary;
import com.smartbank.entity.Customer;
import com.smartbank.exception.BadRequestException;
import com.smartbank.exception.ResourceNotFoundException;
import com.smartbank.repository.AccountRepository;
import com.smartbank.repository.BeneficiaryRepository;
import com.smartbank.repository.CustomerRepository;
import com.smartbank.service.AuditLogService;
import com.smartbank.service.BeneficiaryService;
import com.smartbank.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BeneficiaryServiceImpl implements BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final AuditLogService auditLogService;

    public BeneficiaryServiceImpl(
            BeneficiaryRepository beneficiaryRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            AuditLogService auditLogService) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BeneficiaryDto> getMyBeneficiaries(Long userId) {
        Customer customer = getCustomer(userId);
        return beneficiaryRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(DtoMapper::toBeneficiaryDto)
                .toList();
    }

    @Override
    @Transactional
    public BeneficiaryDto addBeneficiary(Long userId, BeneficiaryRequest request) {
        Customer customer = getCustomer(userId);
        String targetAccountNum = request.accountNumber().trim();

        Account ownAccount = accountRepository.findFirstByCustomerIdOrderByIdAsc(customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Primary account not found"));
        if (ownAccount.getAccountNumber().equals(targetAccountNum)) {
            throw new BadRequestException("SELF_BENEFICIARY", "You cannot add your own account as a beneficiary");
        }
        if (beneficiaryRepository.existsByCustomerIdAndAccountNumber(customer.getId(), targetAccountNum)) {
            throw new BadRequestException("BENEFICIARY_EXISTS", "This account number is already in your beneficiaries");
        }

        Account targetAccount = accountRepository.findByAccountNumber(targetAccountNum)
                .orElseThrow(() -> new ResourceNotFoundException("SmartBank account not found: " + targetAccountNum));

        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setCustomer(customer);
        beneficiary.setBeneficiaryName(targetAccount.getCustomer().getFullName());
        beneficiary.setAccountNumber(targetAccountNum);
        beneficiary.setBankName(request.bankName() != null && !request.bankName().isBlank() ? request.bankName().trim() : "SmartBank");
        beneficiary.setIfscCode(targetAccount.getIfscCode());
        beneficiary.setNickname(request.nickname() != null ? request.nickname().trim() : null);
        beneficiary.setVerified(true);
        beneficiary = beneficiaryRepository.save(beneficiary);

        auditLogService.log(userId, customer.getCustomerId(), "CUSTOMER",
                "ADD_BENEFICIARY", "BENEFICIARY", beneficiary.getId().toString(),
                "Added beneficiary " + targetAccountNum, "SUCCESS");

        return DtoMapper.toBeneficiaryDto(beneficiary);
    }

    @Override
    @Transactional
    public void removeBeneficiary(Long userId, Long beneficiaryId) {
        Customer customer = getCustomer(userId);
        Beneficiary beneficiary = beneficiaryRepository.findByIdAndCustomerId(beneficiaryId, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found"));
        beneficiaryRepository.delete(beneficiary);

        auditLogService.log(userId, customer.getCustomerId(), "CUSTOMER",
                "REMOVE_BENEFICIARY", "BENEFICIARY", String.valueOf(beneficiaryId),
                "Removed beneficiary " + beneficiary.getAccountNumber(), "SUCCESS");
    }

    private Customer getCustomer(Long userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
    }
}
