package com.crm.backend.modules.module01_auth_user_management.mapper;

import com.crm.backend.modules.module01_auth_user_management.dto.team.TeamResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.Team;
import org.springframework.stereotype.Component;

@Component
public class TeamMapper {

    public TeamResponse toResponse(Team team, long activeMemberCount) {
        if (team == null) {
            return null;
        }

        return TeamResponse.builder()
                .id(team.getId())
                .name(team.getName())
                .description(team.getDescription())
                .adminId(team.getAdmin() != null ? team.getAdmin().getId() : null)
                .adminName(team.getAdmin() != null ? team.getAdmin().getFullName() : null)
                .teamLeadId(team.getTeamLead() != null ? team.getTeamLead().getId() : null)
                .teamLeadName(team.getTeamLead() != null ? team.getTeamLead().getFullName() : null)
                .isActive(team.getIsActive())
                .activeMemberCount(activeMemberCount)
                .createdAt(team.getCreatedAt())
                .updatedAt(team.getUpdatedAt())
                .build();
    }
}