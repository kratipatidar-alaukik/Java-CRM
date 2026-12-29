package com.crm.backend.modules.module12_support_ticket_management.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketPriority;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class SupportTicketValidator {

    public void validateStatusTransition(TicketStatus current, TicketStatus target) {
        if (current == target || target == null) {
            return;
        }
        if (current == TicketStatus.CLOSED && target != TicketStatus.REOPENED) {
            throw CrmException.badRequest("Closed tickets must be set to REOPENED before moving to " + target);
        }
    }

    public Instant computeDefaultSla(TicketPriority priority, Instant now) {
        if (priority == null) {
            return now.plus(24, ChronoUnit.HOURS);
        }
        return switch (priority) {
            case URGENT -> now.plus(4, ChronoUnit.HOURS);
            case HIGH -> now.plus(12, ChronoUnit.HOURS);
            case MEDIUM -> now.plus(24, ChronoUnit.HOURS);
            case LOW -> now.plus(48, ChronoUnit.HOURS);
        };
    }
}