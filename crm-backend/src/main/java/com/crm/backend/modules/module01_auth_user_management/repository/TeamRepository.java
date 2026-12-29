package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.Team;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<Team> findByAdminId(Long adminId);

    List<Team> findByTeamLeadId(Long teamLeadId);

    List<Team> findByIsActiveTrue();

    @Query("""
            SELECT t FROM Team t
            LEFT JOIN FETCH t.admin
            LEFT JOIN FETCH t.teamLead
            WHERE t.id = :id
            """)
    Optional<Team> findByIdWithLeaders(@Param("id") Long id);

    @Query(
            value = """
                    SELECT t FROM Team t
                    LEFT JOIN FETCH t.admin a
                    LEFT JOIN FETCH t.teamLead tl
                    WHERE (:activeOnly IS NULL OR t.isActive = :activeOnly)
                      AND (:adminId IS NULL OR a.id = :adminId)
                      AND (:teamLeadId IS NULL OR tl.id = :teamLeadId)
                      AND (:search IS NULL OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(t) FROM Team t
                    LEFT JOIN t.admin a
                    LEFT JOIN t.teamLead tl
                    WHERE (:activeOnly IS NULL OR t.isActive = :activeOnly)
                      AND (:adminId IS NULL OR a.id = :adminId)
                      AND (:teamLeadId IS NULL OR tl.id = :teamLeadId)
                      AND (:search IS NULL OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Team> searchTeams(
            @Param("search") String search,
            @Param("activeOnly") Boolean activeOnly,
            @Param("adminId") Long adminId,
            @Param("teamLeadId") Long teamLeadId,
            Pageable pageable
    );
}
