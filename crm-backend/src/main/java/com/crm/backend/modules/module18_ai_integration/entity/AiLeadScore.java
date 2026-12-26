package com.crm.backend.modules.module18_ai_integration.entity;

import com.crm.backend.common.entity.BaseEntity;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ai_lead_scores")
public class AiLeadScore extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false, unique = true)
    private Lead lead;

    @Column(name = "score", nullable = false)
    private Integer score;

    @Column(name = "tier", nullable = false, length = 20)
    private String tier;

    @Column(name = "factors_json", columnDefinition = "TEXT")
    private String factorsJson;

    @Column(name = "recommendation", length = 1000)
    private String recommendation;

    @Column(name = "provider_mode", nullable = false, length = 40)
    private String providerMode = "CRM_SMART_ENGINE";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scored_by_id")
    private User scoredBy;
}
