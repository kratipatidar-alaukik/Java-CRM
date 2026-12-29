package com.crm.backend.modules.module08_meeting_calendar.entity;

import com.crm.backend.common.entity.BaseEntity;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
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
@Table(name = "meetings")
public class Meeting extends BaseEntity {

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "meeting_type", nullable = false, length = 30)
    private MeetingType meetingType = MeetingType.VIDEO_CALL;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private MeetingStatus status = MeetingStatus.SCHEDULED;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "location", length = 255)
    private String location;

    @Column(name = "meeting_link", length = 500)
    private String meetingLink;

    @Column(name = "agenda", length = 2000)
    private String agenda;

    @Column(name = "outcome_notes", length = 2000)
    private String outcomeNotes;

    @Column(name = "reminder_minutes_before")
    private Integer reminderMinutesBefore = 15;

    @Column(name = "reminder_sent", nullable = false)
    private Boolean reminderSent = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contact_id")
    private Contact contact;

    @Column(name = "lead_id")
    private Long leadId;

    @Column(name = "deal_id")
    private Long dealId;

    @BatchSize(size = 25)
    @OneToMany(mappedBy = "meeting", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MeetingParticipant> participants = new ArrayList<>();

    public void addParticipant(MeetingParticipant participant) {
        participant.setMeeting(this);
        this.participants.add(participant);
    }

    public void clearParticipants() {
        this.participants.forEach(p -> p.setMeeting(null));
        this.participants.clear();
    }
}