package com.crm.backend.modules.module09_activity_management.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import org.springframework.stereotype.Component;

@Component
public class ActivityValidator {

    public void validate(ActivityType activityType, Integer durationMinutes) {
        if (activityType == null) {
            throw CrmException.badRequest("Activity type is required");
        }
        if (durationMinutes != null && durationMinutes < 0) {
            throw CrmException.badRequest("Duration minutes cannot be negative");
        }
    }
}