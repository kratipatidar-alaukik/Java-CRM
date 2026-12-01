package com.crm.backend.modules.module01_auth_user_management.entity;

/**
 * Outcome of a login attempt recorded in login_history.
 */
public enum LoginStatus {

    SUCCESS,
    FAILED,
    INACTIVE_ACCOUNT
}