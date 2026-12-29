package com.crm.backend.modules.module15_notification_management.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UnreadCountResponse {

    private final long unreadCount;
}