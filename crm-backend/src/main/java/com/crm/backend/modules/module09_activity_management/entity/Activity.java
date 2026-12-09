package com.crm.backend.modules.module09_activity_management.entity;

import com.crm.backend.common.entity.BaseEntity;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "activities")
public class Activity extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 30)
    private ActivityType activityType;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", length = 20)
    private ActivityDirection direction;

    @Column(name = "subject", nullable = false, length = 250)
    private String subject;

    @Column(name = "description", length = 3000)
    private String description;

    @Column(name = "outcome", length = 120)
    private String outcome;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "is_pinned", nullable = false)
    private Boolean isPinned = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contact_id")
    private Contact contact;

    @Column(name = "company_id")
    private Long companyId;

    @Column(name = "lead_id")
    private Long leadId;

    @Column(name = "deal_id")
    private Long dealId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id")
    private Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "performed_by", nullable = false)
    private User performedBy;

    @BatchSize(size = 25)
    @OrderBy("createdAt ASC")
    @OneToMany(mappedBy = "activity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ActivityComment> comments = new ArrayList<>();

    public void addComment(ActivityComment comment) {
        comment.setActivity(this);
        this.comments.add(comment);
    }
}