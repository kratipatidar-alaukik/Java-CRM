package com.crm.backend.modules.module06_deal_pipeline.entity;

import lombok.Getter;

@Getter
public enum DealStage {
    NEW(10),
    CONTACTED(20),
    QUALIFIED(40),
    PROPOSAL(60),
    NEGOTIATION(80),
    WON(100),
    LOST(0);

    private final int defaultProbability;

    DealStage(int defaultProbability) {
        this.defaultProbability = defaultProbability;
    }

    public boolean isClosed() {
        return this == WON || this == LOST;
    }
}