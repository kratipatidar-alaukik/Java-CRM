package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.login_history.LoginHistoryResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.LoginHistory;
import com.crm.backend.modules.module01_auth_user_management.entity.LoginStatus;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.mapper.LoginHistoryMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.LoginHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginHistoryService {

    private final LoginHistoryRepository loginHistoryRepository;
    private final LoginHistoryMapper loginHistoryMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(User user, String ipAddress, String userAgent) {
        loginHistoryRepository.save(LoginHistory.success(user, ipAddress, userAgent));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailed(String email, String reason, String ipAddress, String userAgent) {
        loginHistoryRepository.save(LoginHistory.failed(email, reason, ipAddress, userAgent));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordInactiveAccount(User user, String ipAddress, String userAgent) {
        loginHistoryRepository.save(LoginHistory.inactiveAccount(user, ipAddress, userAgent));
    }

    @Transactional(readOnly = true)
    public PagedResponse<LoginHistoryResponse> searchLoginHistory(
            Long userId,
            LoginStatus status,
            String email,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        String normalizedEmail = (email == null || email.isBlank()) ? null : email.trim();
        Page<LoginHistoryResponse> page = loginHistoryRepository
                .searchLoginHistory(userId, status, normalizedEmail, excludeSuperAdmin, pageable)
                .map(loginHistoryMapper::toResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<LoginHistoryResponse> getMyLoginHistory(Long userId, Pageable pageable) {
        Page<LoginHistoryResponse> page = loginHistoryRepository
                .findByUserIdOrderByLoggedInAtDesc(userId, pageable)
                .map(loginHistoryMapper::toResponse);
        return PagedResponse.from(page);
    }
}