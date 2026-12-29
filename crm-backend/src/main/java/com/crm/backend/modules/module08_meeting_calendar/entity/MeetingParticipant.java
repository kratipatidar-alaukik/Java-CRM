package com.crm.backend.modules.module08_meeting_calendar.entity;

import com.crm.backend.common.entity.BaseEntity;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "meeting_participants")
public class MeetingParticipant extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meeting_id", nullable = false)
    private Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contact_id")
    private Contact contact;

    @Column(name = "external_email", length = 180)
    private String externalEmail;

    @Column(name = "external_name", length = 150)
    private String externalName;

    @Enumerated(EnumType.STRING)
    @Column(name = "rsvp_status", nullable = false, length = 30)
    private ParticipantStatus rsvpStatus = ParticipantStatus.INVITED;

    @Column(name = "is_required", nullable = false)
    private Boolean isRequired = true;
}