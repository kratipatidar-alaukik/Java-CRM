package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.dto.team.TeamMembersRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.team.TeamRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.team.TeamResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.Team;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.mapper.TeamMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.TeamRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final TeamMapper teamMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public TeamResponse createTeam(TeamRequest request, CustomUserDetails actor, String ipAddress) {
        String name = request.getName().trim();
        if (teamRepository.existsByNameIgnoreCase(name)) {
            throw CrmException.conflict("A team with name '" + name + "' already exists");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User admin = resolveAdmin(request.getAdminId(), actorUser);
        User teamLead = resolveTeamLead(request.getTeamLeadId());

        Team team = new Team();
        team.setName(name);
        team.setDescription(trimOrNull(request.getDescription()));
        team.setAdmin(admin);
        team.setTeamLead(teamLead);
        team.setIsActive(request.getIsActive() != null ? request.getIsActive() : true);

        Team saved = teamRepository.save(team);

        auditLogService.log(
                actorUser,
                "TEAM_CREATED",
                "Team",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        return teamMapper.toResponse(saved, 0L);
    }

    @Transactional(readOnly = true)
    public PagedResponse<TeamResponse> listTeams(
            String search,
            Boolean activeOnly,
            Long adminId,
            Long teamLeadId,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long effectiveTeamLeadId = teamLeadId;
        if (actor.getRoleName() == RoleName.TEAM_LEAD) {
            effectiveTeamLeadId = actor.getId();
        }

        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

        Page<TeamResponse> page = teamRepository
                .searchTeams(normalizedSearch, activeOnly, adminId, effectiveTeamLeadId, pageable)
                .map(team -> teamMapper.toResponse(
                        team,
                        userRepository.countByTeamIdAndIsActiveTrue(team.getId())
                ));

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public TeamResponse getTeamById(Long id, CustomUserDetails actor) {
        Team team = teamRepository.findByIdWithLeaders(id)
                .orElseThrow(() -> CrmException.notFound("Team not found with id: " + id));

        if (actor.getRoleName() == RoleName.TEAM_LEAD
                && (team.getTeamLead() == null || !actor.getId().equals(team.getTeamLead().getId()))) {
            throw CrmException.forbidden("You do not have permission to view this team");
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE && !id.equals(actor.getTeamId())) {
            throw CrmException.forbidden("You do not have permission to view this team");
        }

        long memberCount = userRepository.countByTeamIdAndIsActiveTrue(team.getId());
        return teamMapper.toResponse(team, memberCount);
    }

    @Transactional
    public TeamResponse updateTeam(
            Long id,
            TeamRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Team team = teamRepository.findByIdWithLeaders(id)
                .orElseThrow(() -> CrmException.notFound("Team not found with id: " + id));

        String name = request.getName().trim();
        if (teamRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw CrmException.conflict("A team with name '" + name + "' already exists");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        team.setName(name);
        team.setDescription(trimOrNull(request.getDescription()));

        if (request.getAdminId() != null) {
            team.setAdmin(resolveAdmin(request.getAdminId(), actorUser));
        }
        if (request.getTeamLeadId() != null) {
            team.setTeamLead(resolveTeamLead(request.getTeamLeadId()));
        }
        if (request.getIsActive() != null) {
            team.setIsActive(request.getIsActive());
        }

        Team saved = teamRepository.save(team);

        auditLogService.log(
                actorUser,
                "TEAM_UPDATED",
                "Team",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        long memberCount = userRepository.countByTeamIdAndIsActiveTrue(saved.getId());
        return teamMapper.toResponse(saved, memberCount);
    }

    @Transactional
    public TeamResponse assignMembers(
            Long teamId,
            TeamMembersRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Team team = teamRepository.findByIdWithLeaders(teamId)
                .orElseThrow(() -> CrmException.notFound("Team not found with id: " + teamId));

        if (actor.getRoleName() == RoleName.TEAM_LEAD
                && (team.getTeamLead() == null || !actor.getId().equals(team.getTeamLead().getId()))) {
            throw CrmException.forbidden("Team Leads can only manage members of their own team");
        }

        List<User> users = userRepository.findAllById(request.getUserIds());
        if (users.size() != request.getUserIds().size()) {
            throw CrmException.badRequest("One or more user IDs do not exist");
        }

        for (User user : users) {
            if (user.getRoleName() == RoleName.SUPER_ADMIN) {
                throw CrmException.badRequest("SUPER_ADMIN cannot be assigned as a team member");
            }
            user.setTeam(team);
        }
        userRepository.saveAll(users);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        auditLogService.log(
                actorUser,
                "TEAM_MEMBERS_ASSIGNED",
                "Team",
                team.getId(),
                "{\"addedCount\":" + users.size() + "}",
                ipAddress
        );

        long memberCount = userRepository.countByTeamIdAndIsActiveTrue(team.getId());
        return teamMapper.toResponse(team, memberCount);
    }

    @Transactional
    public TeamResponse removeMember(
            Long teamId,
            Long userId,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Team team = teamRepository.findByIdWithLeaders(teamId)
                .orElseThrow(() -> CrmException.notFound("Team not found with id: " + teamId));

        if (actor.getRoleName() == RoleName.TEAM_LEAD
                && (team.getTeamLead() == null || !actor.getId().equals(team.getTeamLead().getId()))) {
            throw CrmException.forbidden("Team Leads can only manage members of their own team");
        }

        User user = userRepository.findByIdWithDetails(userId)
                .orElseThrow(() -> CrmException.notFound("User not found with id: " + userId));

        if (user.getTeam() == null || !teamId.equals(user.getTeam().getId())) {
            throw CrmException.badRequest("User is not a member of this team");
        }

        user.setTeam(null);
        userRepository.save(user);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        auditLogService.log(
                actorUser,
                "TEAM_MEMBER_REMOVED",
                "Team",
                team.getId(),
                "{\"removedUserId\":" + userId + "}",
                ipAddress
        );

        long memberCount = userRepository.countByTeamIdAndIsActiveTrue(team.getId());
        return teamMapper.toResponse(team, memberCount);
    }

    private User resolveAdmin(Long adminId, User actorUser) {
        if (adminId == null) {
            return actorUser.getRoleName() == RoleName.ADMIN ? actorUser : null;
        }
        User admin = userRepository.findByIdWithDetails(adminId)
                .orElseThrow(() -> CrmException.notFound("Admin user not found with id: " + adminId));
        if (admin.getRoleName() != RoleName.ADMIN) {
            throw CrmException.badRequest("Assigned team admin must have role ADMIN");
        }
        return admin;
    }

    private User resolveTeamLead(Long teamLeadId) {
        if (teamLeadId == null) {
            return null;
        }
        User lead = userRepository.findByIdWithDetails(teamLeadId)
                .orElseThrow(() -> CrmException.notFound("Team Lead user not found with id: " + teamLeadId));
        if (lead.getRoleName() != RoleName.TEAM_LEAD) {
            throw CrmException.badRequest("Assigned team lead must have role TEAM_LEAD");
        }
        return lead;
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}