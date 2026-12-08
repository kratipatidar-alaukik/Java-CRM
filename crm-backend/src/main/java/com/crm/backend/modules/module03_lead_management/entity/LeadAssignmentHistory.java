package com.crm.backend.modules.module03_lead_management.entity;

import com.crm.backend.modules.module01_auth_user_management.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "lead_assignment_history")
public class LeadAssignmentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_user_id")
    private User fromUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_user_id", nullable = false)
    private User toUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by_id", nullable = false)
    private User assignedBy;

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    public static LeadAssignmentHistory create(
            Lead lead,
            User fromUser,
            User toUser,
            User assignedBy,
            String reason
    ) {
        LeadAssignmentHistory history = new LeadAssignmentHistory();
        history.setLead(lead);
        history.setFromUser(fromUser);
        history.setToUser(toUser);
        history.setAssignedBy(assignedBy);
        history.setReason(reason);
        history.setAssignedAt(Instant.now());
        return history;
    }
}