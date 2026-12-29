package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    /**
     * Loads user + role + role.permissions + manager + team in one query.
     * Used by CustomUserDetailsService and AuthService.
     */
    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.role r
            LEFT JOIN FETCH r.permissions
            LEFT JOIN FETCH u.manager
            LEFT JOIN FETCH u.team
            WHERE LOWER(u.email) = LOWER(:email)
            """)
    Optional<User> findByEmailWithAuthDetails(@Param("email") String email);

    @Query("""
            SELECT u FROM User u
            JOIN FETCH u.role
            LEFT JOIN FETCH u.manager
            LEFT JOIN FETCH u.team
            WHERE u.id = :id
            """)
    Optional<User> findByIdWithDetails(@Param("id") Long id);

    List<User> findByManagerId(Long managerId);

    List<User> findByTeamId(Long teamId);

    @Query("SELECT COUNT(u) FROM User u WHERE u.role.name = :roleName")
    long countByRoleName(@Param("roleName") RoleName roleName);

    long countByTeamIdAndIsActiveTrue(Long teamId);

    long countByManagerIdAndIsActiveTrue(Long managerId);

    default Page<User> searchUsers(
            String search,
            RoleName roleName,
            boolean excludeSuperAdmin,
            Boolean activeOnly,
            Long teamId,
            Long managerId,
            Pageable pageable
    ) {
        return searchUsersWithExcludedRole(
                search, roleName, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null,
                activeOnly, teamId, managerId, pageable
        );
    }

    @Query(
            value = """
                    SELECT u FROM User u
                    JOIN FETCH u.role r
                    LEFT JOIN FETCH u.manager m
                    LEFT JOIN FETCH u.team t
                    WHERE (:roleName IS NULL OR r.name = :roleName)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:activeOnly IS NULL OR u.isActive = :activeOnly)
                      AND (:teamId IS NULL OR t.id = :teamId)
                      AND (:managerId IS NULL OR m.id = :managerId)
                      AND (:search IS NULL
                           OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(u) FROM User u
                    JOIN u.role r
                    LEFT JOIN u.manager m
                    LEFT JOIN u.team t
                    WHERE (:roleName IS NULL OR r.name = :roleName)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:activeOnly IS NULL OR u.isActive = :activeOnly)
                      AND (:teamId IS NULL OR t.id = :teamId)
                      AND (:managerId IS NULL OR m.id = :managerId)
                      AND (:search IS NULL
                           OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<User> searchUsersWithExcludedRole(
            @Param("search") String search,
            @Param("roleName") RoleName roleName,
            @Param("excludedRole") RoleName excludedRole,
            @Param("activeOnly") Boolean activeOnly,
            @Param("teamId") Long teamId,
            @Param("managerId") Long managerId,
            Pageable pageable
    );
}