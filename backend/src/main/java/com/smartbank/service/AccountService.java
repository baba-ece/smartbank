package com.smartbank.service;

import com.smartbank.dto.account.AccountSummaryDto;
import com.smartbank.dto.account.DashboardSummaryDto;
import com.smartbank.dto.account.ProfileDto;
import com.smartbank.dto.account.UpdateProfileRequest;
import com.smartbank.entity.Account;

public interface AccountService {
    AccountSummaryDto getAccountSummary(Long userId);
    DashboardSummaryDto getDashboardSummary(Long userId);
    ProfileDto getProfile(Long userId);
    ProfileDto updateProfile(Long userId, UpdateProfileRequest request);
    Account getPrimaryAccountByUserId(Long userId);
}
