package com.crm.backend.modules.module04_contact_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContactRepository extends JpaRepository<Contact, Long> {

    Optional<Contact> findByEmailIgnoreCase(String email);

    Optional<Contact> findFirstByPhone(String phone);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    @Query("""
            SELECT c FROM Contact c
            JOIN FETCH c.owner o
            LEFT JOIN FETCH o.team
            LEFT JOIN FETCH o.manager
            JOIN FETCH c.createdBy
            WHERE c.id = :id
            """)
    Optional<Contact> findByIdWithDetails(@Param("id") Long id);

    default Page<Contact> searchContacts(
            String search,
            Long companyId,
            Boolean isArchived,
            Long ownerId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchContactsWithExcludedRole(
                search, companyId, isArchived, ownerId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT c FROM Contact c
                    JOIN FETCH c.owner o
                    JOIN o.role r
                    LEFT JOIN FETCH o.team t
                    LEFT JOIN FETCH o.manager m
                    JOIN FETCH c.createdBy
                    WHERE (:isArchived IS NULL OR c.isArchived = :isArchived)
                      AND (:companyId IS NULL OR c.companyId = :companyId)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR t.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(c.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.companyName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM Contact c
                    JOIN c.owner o
                    JOIN o.role r
                    LEFT JOIN o.team t
                    LEFT JOIN o.manager m
                    WHERE (:isArchived IS NULL OR c.isArchived = :isArchived)
                      AND (:companyId IS NULL OR c.companyId = :companyId)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR t.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(c.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.companyName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Contact> searchContactsWithExcludedRole(
            @Param("search") String search,
            @Param("companyId") Long companyId,
            @Param("isArchived") Boolean isArchived,
            @Param("ownerId") Long ownerId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );

    default List<Contact> findActiveForDropdown(
            Long ownerId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin
    ) {
        return findActiveForDropdownWithExcludedRole(
                ownerId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT c FROM Contact c
            JOIN FETCH c.owner o
            JOIN o.role r
            LEFT JOIN FETCH o.team t
            LEFT JOIN FETCH o.manager m
            WHERE c.isArchived = false
              AND (:ownerId IS NULL OR o.id = :ownerId)
              AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR t.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL OR r.name <> :excludedRole)
            ORDER BY c.firstName ASC, c.lastName ASC
            """)
    List<Contact> findActiveForDropdownWithExcludedRole(
            @Param("ownerId") Long ownerId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );

    default long countActiveContacts(Long ownerId, Long teamLeadScopeId, boolean excludeSuperAdmin) {
        return countActiveContactsWithExcludedRole(
                ownerId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT COUNT(c) FROM Contact c
            JOIN c.owner o
            JOIN o.role r
            LEFT JOIN o.team t
            LEFT JOIN o.manager m
            WHERE c.isArchived = false
              AND (:ownerId IS NULL OR o.id = :ownerId)
              AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR t.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL OR r.name <> :excludedRole)
            """)
    long countActiveContactsWithExcludedRole(
            @Param("ownerId") Long ownerId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );
}